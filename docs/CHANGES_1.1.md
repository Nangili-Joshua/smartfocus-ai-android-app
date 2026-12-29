# Version 1.1.0: detection that stops scrolling

Reported: scrolling in the real YouTube and Instagram was not stopped. Version 1.1.0 fixes the weaknesses that were found in the code. Each phase guide shows the code as it was in its own phase; the files in `app/` are always the current ones.

| Problem | Change |
|---|---|
| The Home screen showed the step "turn on detection" only after Usage Access was allowed | It is now the first card, and it cannot be hidden |
| The accessibility switch can be on while Android is not running detection | The Home screen says **Detection has stopped** and what to do |
| You could not see whether detection worked | The Home screen shows the apps, the last look and its result |
| Apps that do not report a scroll direction were ignored | Only scrolls that are clearly sideways are ignored |
| Scrolling counted only after 10 swipes in 60 seconds | 6 swipes in 30 seconds |
| Swipes in a video feed were forgotten after 20 seconds without a swipe | They are remembered for 3 minutes |
| Very large screens were read only partly | Known player names are looked up directly, and more parts are read |
| You had to wait 60 seconds | 20 seconds in new installations. **Block short videos at once** on the Home screen removes the wait. |

**Block short videos at once** blocks everything that is recognised as a short video or endless scrolling, unless its title was judged as learning. It is off until you choose it.

## Check it

1. Open SmartFocus. The first card must say **SmartFocus is watching** and list YouTube and Instagram.
2. Tap **Block short videos at once**.
3. Open Shorts or Reels. A SmartFocus screen should cover the app within a few seconds.
4. If not, go back to SmartFocus and read the line **Last look**. Then open **Settings** > **Test it** > **Copy technical details**.
