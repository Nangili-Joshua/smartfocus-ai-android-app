# Training the title classifier

You do not need this folder to build the app. It shows how `app/src/main/assets/title_classifier.tflite` was made and lets you train it again.

## Data

- 16,533 YouTube titles with YouTube's own category, from 357 small public CSV files on GitHub (exports of the YouTube Data API). Files with made-up titles were removed.
- 24,727 titles of courses, from public course lists on GitHub. 3,000 of them were used.

The titles themselves are not included. Only the trained model is.

**Learning** means YouTube's categories Education and Science & Technology. **Entertainment** means Music, Sports, Gaming, Comedy and Entertainment. Categories that mix both, such as People & Blogs, Howto and News, were left out.

## Result

Measured with the finished file on 2,492 titles from channels that were not used for training:

| | Learning titles | Entertainment titles |
|---|---|---|
| Says "learning" | 14% | 1% |
| Says "entertainment" | 1% | 28% |
| Not sure | the rest | the rest |

So it rarely says the opposite of the truth, but it is **not sure about 72%** of titles. This is on purpose: with the limits at 0.5 it would answer every time, and be wrong about 3 times in 10.

Known weaknesses: only 627 of the learning titles are real videos, many of them gadget reviews that YouTube files under Science & Technology; few titles are Indian exam or school videos; titles not in Latin letters are never judged.

## Train it again

```bash
pip install tensorflow-cpu "numpy<2.4" pandas scikit-learn
```

```bash
python train.py titles.csv courses.csv output_folder
```

`titles.csv` needs the columns `title`, `category_id` and `channel`. `courses.csv` needs `title`. Copy the new `title_classifier.tflite` to `app/src/main/assets/` and `title_cases.json` to `app/src/test/resources/`.
