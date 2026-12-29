"""Trains the title classifier and writes title_classifier.tflite.

Usage: python train.py titles.csv courses.csv output_folder
  titles.csv   columns: title, category_id (YouTube's own numbers), channel
  courses.csv  column:  title
"""
import json
import sys

import numpy as np
import pandas as pd
import tensorflow as tf
from sklearn.model_selection import GroupShuffleSplit

from features import SIZE, slots, words

LEARNING = {27, 28}  # Education, Science & Technology
ENTERTAINMENT = {10, 17, 20, 23, 24}  # Music, Sports, Gaming, Comedy, Entertainment
# Other categories, such as People & Blogs, Howto & Style and News, mix both kinds and are left out.

tf.keras.utils.set_random_seed(7)


def matrix(titles):
    x = np.zeros((len(titles), SIZE), dtype=np.float32)
    for row, title in enumerate(titles):
        x[row, list(slots(title))] = 1.0
    # Long titles must not count for more than short ones.
    return x / np.maximum(np.linalg.norm(x, axis=1, keepdims=True), 1e-6)


titles, courses, out = pd.read_csv(sys.argv[1]), pd.read_csv(sys.argv[2]), sys.argv[3]
titles = titles[titles.category_id.isin(LEARNING | ENTERTAINMENT)].copy()
titles["learning"] = titles.category_id.isin(LEARNING).astype(int)
titles["channel"] = titles.channel.fillna("").astype(str)
# A channel is never in two parts, so the test shows how well new channels are judged.
groups = np.where(titles.channel == "", titles.title, titles.channel)
rest, test = next(GroupShuffleSplit(1, test_size=0.2, random_state=1).split(titles, groups=groups))
train, tune = next(GroupShuffleSplit(1, test_size=0.2, random_state=2).split(rest, groups=groups[rest]))
train, tune = titles.iloc[rest[train]], titles.iloc[rest[tune]]
test = titles.iloc[test]
print({n: d.learning.value_counts().to_dict() for n, d in (("train", train), ("tune", tune), ("test", test))})

courses = courses[courses.title.map(lambda t: len(words(t)) >= 3)].sample(3000, random_state=1)
x = matrix(list(train.title) + list(courses.title))
y = np.array(list(train.learning) + [1] * len(courses), dtype=np.float32)
youtube_learning = train.learning.sum()
# Both sides weigh the same, and real video titles count for more than course titles.
weight = np.concatenate([
    np.where(train.learning == 1, 0.35 / youtube_learning, 0.5 / (train.learning == 0).sum()),
    np.full(len(courses), 0.15 / len(courses)),
])
weight = (weight / weight.mean()).astype(np.float32)

model = tf.keras.Sequential([
    tf.keras.Input((SIZE,)),
    tf.keras.layers.Dropout(0.3),
    tf.keras.layers.Dense(24, activation="relu", kernel_regularizer=tf.keras.regularizers.l2(1e-4)),
    tf.keras.layers.Dropout(0.4),
    tf.keras.layers.Dense(1, activation="sigmoid"),
])
model.compile("adam", "binary_crossentropy", weighted_metrics=[])
stop = tf.keras.callbacks.EarlyStopping("val_loss", patience=3, restore_best_weights=True)
tune_weight = np.where(tune.learning == 1, 0.5 / tune.learning.sum(), 0.5 / (tune.learning == 0).sum()) * len(tune)
model.fit(x, y, sample_weight=weight, epochs=30, batch_size=128, verbose=0, callbacks=[stop],
          validation_data=(matrix(tune.title), tune.learning.values.astype("float32"), tune_weight.astype("float32")))

converter = tf.lite.TFLiteConverter.from_keras_model(model)
converter.optimizations = [tf.lite.Optimize.DEFAULT]
data = converter.convert()
open(f"{out}/title_classifier.tflite", "wb").write(data)

# Everything below measures the finished file, not the training model.
runner = tf.lite.Interpreter(model_content=data)
runner.allocate_tensors()
inp, outp = runner.get_input_details()[0]["index"], runner.get_output_details()[0]["index"]


def predict(items):
    result = []
    for row in matrix(items):
        runner.set_tensor(inp, row[None])
        runner.invoke()
        result.append(float(runner.get_tensor(outp)[0, 0]))
    return np.array(result)


def report(name, data, low, high):
    p, real = predict(data.title), data.learning.values
    balanced = ((p >= 0.5)[real == 1].mean() + (p < 0.5)[real == 0].mean()) / 2
    print(f"{name}: balanced accuracy {balanced:.3f}")
    for label, chosen, truth in (("learning", p >= high, 1), ("entertainment", p <= low, 0)):
        share = [(chosen[real == k]).mean() for k in (0, 1)]
        # Precision as it would be if both kinds were equally common.
        precision = share[truth] / max(sum(share), 1e-9)
        print(f"  says {label}: {share[truth]:.2f} of real {label} titles, "
              f"{share[1 - truth]:.2f} of the others, balanced precision {precision:.3f}")
    print(f"  unsure: {((p > low) & (p < high)).mean():.2f}")
    return p


for low, high in ((0.5, 0.5), (0.4, 0.6), (0.3, 0.7), (0.25, 0.75), (0.2, 0.8)):
    print("limits", low, high)
    report("tune", tune, low, high)
low, high = 0.2, 0.7  # chosen on the tuning titles: strict before calling anything entertainment
print("FINAL"); p = report("test", test, low, high)
print("file size", len(data))
samples = ["Physics class 12 chapter 1 in one shot", "Learn Python in 10 minutes", "Photosynthesis explained",
           "How to solve quadratic equations", "Funny cat compilation #shorts", "Official music video", "GTA 5 funny moments",
           "Bigg Boss latest episode promo", "India vs Australia highlights", "UPSC current affairs lecture",
           "My morning routine", "Wait for the end 😂😂 #shorts #viral #trending", "History of the Roman Empire documentary",
           "Prank on my brother gone wrong", "IELTS speaking tips band 9"]
for s, v in zip(samples, predict(samples)): print(f"{v:.2f} {s}")
cases = samples + list(test.title.sample(35, random_state=4))
json.dump([{"title": t, "slots": sorted(slots(t)), "score": round(float(v), 4)} for t, v in zip(cases, predict(cases))],
          open(f"{out}/title_cases.json", "w"), ensure_ascii=True)
