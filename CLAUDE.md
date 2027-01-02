# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A GitHub Pages site (`onelaview.github.io`) hosting self-contained kids' learning web games. There is no build system, no package manager, no tests, and no dependencies — every page is a single `index.html` with inline `<style>` and `<script>`. Nothing is transpiled or bundled; what is committed is what is served.

Deploy = push to `main`. GitHub Pages serves the repo root, so `bcc185-global/color-count-quest/index.html` is live at `/bcc185-global/color-count-quest/`.

There is currently no root `index.html`; `bcc185-global/index.html` is the hub landing page.

## Working on it

- Preview by opening the file directly (`open bcc185-global/color-count-quest/index.html`) or serving the root with `python3 -m http.server`. Speech synthesis and `localStorage` both work from `file://` in Safari/Chrome.
- Target device is a phone in portrait: the game page is `position: fixed; inset: 0` with `overflow: hidden`, sized in `vw` and `clamp()`. Any new UI must fit without scrolling the page — flex the stage, don't add height.
- Test icon and layout changes against edge cases baked into the data: the longest word (`backpack`), `white` (`#ffffff`) on a white card, and `black`. Several past commits exist purely because artwork disappeared on a white fill or two objects rendered identically.

## Architecture of the game page

`bcc185-global/color-count-quest/index.html` is one script with four layers:

1. **Data** — `COLORS`, `NUMWORDS` (zero…twenty), `OBJECTS`. Adding an entry to `OBJECTS` requires a matching key in `SVG`; every mini game samples these arrays, so one addition flows into all six games.
2. **Icons** — `SVG` maps an icon name to inner markup for a `0 0 100 100` viewBox. `iconSVG(name, hex, cls)` wraps it with `fill="currentColor"` and `color: <hex>`, so **the object's fill is the quiz's color answer**. Details that must stay visible regardless of that fill are drawn with explicit `#000000xx` / `#ffffffxx` overlays, or as a light halo stroke under a dark stroke (see `book`). Never hardcode a fill on the main body shape.
3. **Shared shell** — `screenFrame(title, onRepeat)` rebuilds `#app` (top bar + optional progress pill) and returns the screen container; `choiceButtons()` renders answer buttons and handles right/wrong styling, star award, and the callback; `speak()`, `burst()`, `addStar()`, `finish()`.
4. **Mini games** — `startListen`, `startWhats`, `startCount`, `startYesNo`, `startSpell`, `startAge`, registered in `MODES` (menu cards) and `START` (id → function).

### Round flow

`launch(fn)` resets `roundNum`, sets `quizMode`, and remembers `currentStart` for "Play again". Each mini game's `start*` renders exactly one question and calls `advance(sameStartFn)` after a correct answer; `advance` increments `roundNum` and either re-renders or shows `finish()` at `ROUNDS` (10). A mini game that is not a 10-question quiz opts out by setting `quizMode = false` and calling `finish({...})` itself — `startAge` does this, which is also why it is special-cased in `menu()` rather than going through `launch`.

Star count persists in `localStorage` under `ccq_stars`.

### Audio

`speak()` uses the Web Speech API. Mobile browsers only allow it after a user gesture, hence the `#start` overlay whose button calls `speak(" ")` before showing the menu — do not remove that unlock. Each screen speaks its prompt via `setTimeout(repeat, 350)` and exposes the same `repeat` through the 🔊 button in the top bar. Don't speak the answer before the child has picked it (a past commit removed exactly that).

## Architecture of Touch Math

`bcc185-global/touch-game-math/index.html` — Grade 1 addition/subtraction, one blank per equation, 4 choices, 10 questions, 30s each.

Unlike Color & Count Quest this page does **not** rebuild the whole screen per question: `#app` is static markup and `nextQuestion()` only refills `#eqEl` / `#choicesEl`, so the timer bar animates continuously across rounds.

- `makeQuestion()` picks the operands first and derives the result, which is what keeps every number inside `0..MAX_RESULT` and subtraction non-negative. Both operands are forced `>= 1` so no `n + 0` freebies. `seen` blocks a repeat within one game. Blank slot is 0/1/2 = a/b/result, weighted toward the result.
- `buildChoices()` returns the answer plus 3 near misses (±1, ±2, then ±3/±5/±10), clamped to range and de-duplicated.
- Timer is one `requestAnimationFrame` loop over `endsAt`/`totalMs`; the "+5s" power calls `addTime()` which bumps **both**, so the bar stays proportional instead of jumping past 100%.
- Scoring: `BASE_POINTS + SPEED_BONUS × whole seconds left`, doubled when `x2Armed`. Only a **first-try** correct answer scores — a wrong tap sets `q.missed`, disables that tile, and leaves the clock running so the child can still find the answer.
- Powers live in `game.powersLeft` (one use each per game) and are applied by the `POWERS` map; a handler returning `false` (50:50 with nothing left to remove) keeps the power unspent. 50:50 cuts up to 2 wrong tiles, so it can leave fewer than 2 live tiles if the child already tapped a wrong one.
- `game.active` guards the queued `setTimeout(nextQuestion)` so leaving via 🏠 mid-round doesn't restart the timer behind the start screen.
- Persisted keys: `tgm_best` (high score), `tgm_sound` (speech on/off).

## Architecture of ไตรยางศ์ Tone Sort

`bcc185-global/thai-tone-sort/index.html` — sort all 44 Thai consonants (ก–ฮ) into the three
tone classes. No timer; marking happens only once every letter is in a box.

- `LETTERS` is the single source of truth: `[letter, Thai name, romanisation, emoji, class]`
  with class `h` (สูง, 11), `m` (กลาง, 9), `l` (ต่ำ, 24). The counts are fixed by Thai
  orthography — if you touch this array, re-check those three totals and that it still covers
  ก–ฮ exactly once.
- State is two lists: `game.left` (still to place, `left[0]` is the card on screen) and
  `game.answers` (`{it, cls}` in placement order). Placing shifts from one into the other;
  tapping a letter chip inside a box, or `↺ ย้อนกลับ`, moves it back with `unshift`, so the
  child can revise everything before checking. `check()` refuses to run while `game.left` is
  non-empty, and `#checkBtn` only unhides when the card is gone.
- The card is dragged with pointer capture. `.dragging` sets `pointer-events:none` so
  `elementFromPoint` sees the box underneath rather than the card itself — capture keeps
  delivering the move/up events to the card regardless.
- `[hidden]` is `!important` on purpose: `#card` sets `display:flex` at id specificity and
  would otherwise stay visible when hidden. Same trap applies to any new id-styled element.
- `#game > .stage` and `#game > .boxes` need their own id-level `flex` rules, because
  `#game > *` sets `flex:none` and out-specifies a class selector. Without them the screen
  does not fill the phone.
- Audio is entirely synthesised — there are no asset files. `ac()` builds the graph on the
  first user gesture; `sfx()` plays short envelopes, and `musicTick()` is a lookahead
  scheduler running a four-bar I–vi–IV–V loop through `musG`. Toggling music only ramps
  `musG.gain`, so the loop stays in step. `speak()` reads the consonant name with `lang="th-TH"`.
- Persisted keys: `tts_best` (best percentage), `tts_sound`, `tts_music`.

## Architecture of ตะลุยป่าล่าสระ (Jungle Vowel Splash)

`bcc185-global/thai-vowel-jungle/index.html` — pick one of three Thai vowels (เอีย, อัว, อะ),
then tap only the tossed fruits whose word uses it. 5 minutes, 3 hearts, no penalty for
letting a fruit fall past.

- The only **canvas** game here: `#cv` is a transparent full-screen canvas above an inline-SVG
  jungle scene and below the DOM HUD. The HUD is `pointer-events:none` apart from its buttons,
  so taps fall through to the canvas. Everything is laid out in CSS pixels; `resize()` rescales
  the backing store by DPR and re-applies `setTransform`, so no coordinate conversion is needed
  when hit-testing a `pointerdown`.
- `WORDS` is the single source of truth and its invariant is what makes the game gradable:
  every word in `eia`/`ua`/`a` uses **only** that vowel out of the three, and `other` (the
  always-wrong fruits) uses none of them. Tone marks sit between the vowel parts (`รั้ว`,
  `เลี้ยง`), so check membership on a tone-stripped copy, not with a plain `includes("ัว")`.
  A round's distractors are the other two vowel lists plus `other` — the contrast between the
  three taught vowels is the point.
- One `requestAnimationFrame` loop with a `dt` clamped to 50 ms. `G.started` gates it: while the
  3-2-1 countdown runs, `update()` returns early so the clock and spawner stay frozen, and the
  countdown hides itself only once it goes past `-0.7`s. (Gating on `G.countdown > 0` instead
  leaves the "ไปเลย!" overlay on screen forever, because the block stops running at zero.)
- Fruits are ballistic: `spawn()` picks an apex as a fraction of `H` and derives the launch
  velocity from `g`, which keeps the flight ~2.5 s — long enough for a ป.1 reader — regardless
  of screen height. The body rotates, but `drawLabel()` draws the word upright on a white plate
  afterwards and shrinks the font to fit `2.15 × r`, so the word is always readable.
- A wrong tap sets `f.wrongTapped` rather than removing the fruit: it costs one heart, greys the
  fruit and stamps an ✗, and further taps on that same fruit are ignored — otherwise a child
  could drain all three hearts on one fruit.
- Audio mirrors Thai Tone Sort (`musG`/`sfxG` split, lookahead scheduler) but the loop is a
  jungle groove — tom, `shaker()` white-noise bursts and a pentatonic marimba over a 4-bar bass.
- Persisted keys: `tvj_best_<vowel id>`, `tvj_sound`, `tvj_music`.

## Architecture of 笔画英雄 (Stroke Hero)

`bcc185-global/chinese-stroke-trace/index.html` — trace the strokes of a hanzi in the right
order while a TNT fuse burns down. 1:30 of fuse, no per-stroke clock.

- `CHARS` is the single source of truth and is **generated — never hand-edit it**. Each
  entry's `s` is that character's strokes as centre-line polylines in a 0..100 box, in
  official stroke order (笔顺). It covers 一..十 plus the vocabulary from the child's P.1 HSK
  worksheets (今天/明天/昨天, 叫, 名字, 学生, 学校, 老师, 回, 家, 爱, 开, 汉语, 号, 月);
  `newGame()` draws one at random, so a game practises one character for its whole 90s.
- The stroke data comes from the `hanzi-writer-data` npm package (Make Me a Hanzi, extracted
  from Arphic fonts). To add characters, re-run the generator: install the package, take each
  glyph's `medians`, map `x/1024*100` and `(900-y)/1024*100` (the dataset measures y upward,
  the renderer flips it), scale into 7..93, simplify with Douglas–Peucker at ~1.1, and emit
  the array. Do not draw strokes by hand — a hand count of 学 gives 7 and the real answer is
  8, and a wrong order teaches the child the wrong thing. The data is redistributed under the
  Arphic Public License; **`ARPHICPL.TXT` must stay beside `index.html`** and the attribution
  comment must stay in the `<head>`.
- Because that data carries no stroke names, `strokeInfo()` derives the Thai instruction from
  the polyline itself: a big enough turn anywhere means "หักมุม" and no name, otherwise length
  and direction pick 点/横/竖/撇/捺. It deliberately names nothing it cannot be sure of.
- The model character stays in `#target` above the board. Only the on-board ghost fades with
  the attempt count — never hide the model, a child cannot write what they cannot see.
- Grading is a checkpoint walk, not a shape comparison. `resample()` lays even checkpoints
  along the stroke and `onMove` advances `tr.reached` only to the *next* one, testing it
  against the segment between the last two pointer samples. Because only the next checkpoint
  can ever be claimed, tracing backwards or hopping ahead scores nothing, and a fast swipe
  still registers (the segment test, not the sample, is what catches checkpoints).
- A stroke is accepted at `NEED` (88%) coverage; the score is mean deviation from the
  polyline, with the first 2 units free, minus 6 per retry. `TOL` (10.5 units) is deliberately
  fat — it is a six-year-old's finger, and tightening it makes the game unplayable before it
  makes it instructive.
- On acceptance the child's raw line is kept faint underneath and the **ideal** stroke is
  stamped on top, so a finished character always reads as a real one no matter how wobbly
  the tracing was. Don't "fix" this by rendering the raw line as the final art.
- The guide fades with `guideLevel()` = attempt-1: dashed path + arrow, then a faint ghost,
  then nothing but the numbered start dot. The cap is 2 only for characters of 6 strokes or
  fewer; anything bigger keeps its ghost, because 10 strokes from memory is not a reasonable
  ask of a six-year-old. `arrowHead()` rotates onto the
  stroke's **last** segment, which is what makes 横折 point down instead of right. An SVG
  `<marker>` was tried first and is the wrong tool: `markerUnits` either scales it by
  stroke-width into something enormous or lands it on top of its own stroke, invisible.
  `arrowHead()` also scales itself down by stroke length, because at full size it is longer
  than a 点 and swallows the stroke it is pointing along (六 starts with one).
- The fuse is one path whose length 0 is the bomb and whose far end is the free tip, so the
  burn is just `stroke-dasharray` cut at `FUSE_L * fraction` with the spark placed by
  `getPointAtLength()`. `buildFuse()` derives the coil's start radius from the lead point, so
  moving the lead does not tear the fuse off the bomb.
- **`#boom` is an SVG `<g>`, so `el.hidden = false` silently does nothing** — the `hidden`
  IDL property only exists on `HTMLElement`. Use `setAttribute`/`removeAttribute`. The same
  trap waits for any other SVG node hidden by that attribute.
- Layout is the only orientation-aware page here: `.top` spans the width and `#panes` splits
  the rest 50/50, `flex-direction: column` in portrait and `row` under
  `@media (orientation: landscape)`, so the bomb keeps about half the screen either way.
- Both SVGs keep a square-ish viewBox with the default `xMidYMid meet`, so `toUnits()` maps a
  touch by `min(width,height)` around the centre. That mapping is what makes the board
  resolution- and rotation-independent; don't swap it for `width`-only scaling.
- `FUSE_MS` (90s) and `targetFor()` are balanced against each other and against the pause
  after a finished character. The target scales with stroke count — 3 good copies for 5
  strokes or fewer, 2 above that — so 爱 (10 strokes) stays as winnable in 90 seconds as 二.
  Stretching the fuse without revisiting the target, or vice versa, makes the game either
  trivial or unwinnable.
- Persisted keys: `cst_best` (best total), `cst_sound`, `cst_music`.

## Architecture of อัศเจรีย์&ไม้ยมก (Mark It)

`bcc185-global/thai-exclaim-yamok/index.html` — fill the blank in a Thai sentence with
either `!` (อัศเจรีย์) or `ๆ` (ไม้ยมก). 100 questions, 11 minutes, two choices, no lives.
The clock is deliberately shorter than the bank: 11 minutes over 100 items is about 6.6s each,
pauses included, so finishing the set is the stretch goal and running out is the normal ending —
which is why `finish()` reports `๔๒ / ๑๐๐ ข้อ` rather than treating a timeout as a loss.

- `YAMOK` and `EXCLAIM` are 50 sentences each, kept apart so the balance stays auditable,
  concatenated into `QUESTIONS` and shuffled per game. `_` marks the blank, and every
  sentence holds exactly one.
- The data carries three invariants, all of them about keeping each item to a **single**
  correct answer:
  1. The word before `_` must be one that genuinely doubles (ยมก) or one that never does
     (อัศเจรีย์). Words like มาก, ฮ่า, ระวัง, หยุด and เร็วเข้า are both in real Thai, so
     they are out.
  2. A ยมก sentence that stops at the blank is ambiguous again — with nothing after it,
     `ดอกมะลิส่งกลิ่นหอม!` is a perfectly good exclamation. Either continue the sentence,
     or end it on a word (`เรื่อยๆ`, `ต่างๆ`, `ซ้ำๆ`, a noun) that cannot be exclaimed.
  3. The mark's **position** must not predict the answer. Exclamations naturally open with
     the คำอุทาน, so a bank written the obvious way lets a child score by tapping `!`
     whenever the blank is second — hence the eleven `...จังเลย_` / `...นะ_` items and the
     seven ยมก sentences that close on the mark. Guessing from position alone scores 54/100;
     re-check that number if you touch the bank.
- `filled(t,a)` renders the answered sentence with the mark coloured, and it is shown on a
  right answer too — seeing the finished sentence is the lesson, not the reward.
- Every ยมก sentence carries a `|` immediately before the word that gets doubled, and no
  อัศเจรีย์ sentence has one. `mkQ()` strips it when `QUESTIONS` is built and keeps the word
  as `q.w`. **This marker is not optional bookkeeping.** `spoken()` reads the sentence back
  on a miss and must say that one word twice, and Thai puts no space between words, so there
  is no way to recover it from the finished string — scanning back to the last space repeats
  the whole phrase ("ฉันไปเยี่ยมคุณยายบ่อย บ่อย" instead of "...คุณยายบ่อยบ่อย"). If you add
  a sentence, mark the word. `q.w` also has to be copied into `game.log` and into the pool
  the retry button builds, or the readback goes silent on the repeat exactly where the child
  needs it.
- `game.pool` is the denominator everywhere (`#pfill`, `#rDone`, the end title), not `TOTAL`
  — `🔁 ทบทวนเฉพาะข้อที่ผิด` replays only the missed items, so a retry round is 3 questions,
  not 3 of 100.
- `finish()` is reached three ways and `game.reason` (`done` / `time` / `quit`) picks the
  medal and title. `⬅` finishes the game and shows the results rather than throwing the
  answers away — but only once something is answered; on question 1 it just goes back.
- Both review panels hide when empty (`$("wrongPanel").hidden=!wrong.length`), as does the
  retry button, so a perfect game shows no ❌ list and a timeout with nothing right shows no
  ✅ list.
- The counters, the lists and the score are in Thai numerals (`th()`); the countdown stays
  Arabic, because a ticking `๒๙:๕๙` is far harder to read at a glance than `29:59`.
- Audio is the synthesised stack shared with Tone Sort and Jungle Vowel (`musG`/`sfxG`,
  lookahead `musicTick()`); `speak()` uses `lang="th-TH"`.
- Persisted keys: `tym_best` (most correct in one game), `tym_sound`, `tym_music`.

## Architecture of ทำจากอะไร? (Made of What)

`bcc185-global/made-of-what/index.html` — a worksheet, not a quiz: 50 objects in one table,
tick each as made of **วัสดุ ๑ ชนิด** or **วัสดุหลายชนิด**, and nothing is marked until the
child presses ตรวจคำตอบ. It reproduces a page from the child's ป.1 science book
(การสังเกตชนิดของวัสดุที่ใช้ทำวัตถุ), so the layout is the point — caption, `ทำจาก` banner
spanning the two tick columns, numbered rows — and it should keep looking like the book.

- `ITEMS` is `[object, 1|2, materials]` and must stay **25 single / 25 multi**. The balance is
  what stops a child scoring by tapping one column straight down, and nothing in the code
  checks it. Every object has to be settleable by a six-year-old looking at the thing: one
  substance all through, or parts they can point at. Anything adults argue over (ลูกฟุตบอล,
  เข็มขัด, ขวดแก้วที่มีฝา) stays out, and materials stay inside the eight the book teaches —
  ไม้ โลหะ แก้ว พลาสติก ยาง กระดาษ ผ้า หิน.
- Note the names: a single-material object is usually *called* after its material (ช้อนไม้,
  หลอดพลาสติก) while a multi one often is not. That is how Thai names real objects, and the
  worksheet does it too, so it is left alone — but เก้าอี้ไม้, ประตูไม้, กระทะเหล็ก and
  สมุดเย็บลวด are in the multi half on purpose, to stop "the name says a material" from
  becoming the whole strategy.
- All 50 rows exist at once. `.tbody` is the only thing that scrolls (`#game` is the usual
  fixed full-screen flex column), so the sticky header, the counter and ตรวจคำตอบ never leave
  the screen. `.thead .span` takes its width from `--cellw` — the same var the cells use — or
  the `ทำจาก` banner stops lining up with the two columns under it.
- `setPick()` is the whole interaction: a tap ticks, the same tap again clears, the other
  column moves the tick. The tick is CSS (`.r.c1 .cell.one .box`), not markup, so a row can
  never show two.
- `check()` refuses to grade a half-finished sheet. Instead of a dead button it scrolls to the
  first blank row, flashes it, and says how many are left — a child who cannot find the one
  they skipped in 50 rows will just press the button again.
- `finish()` grades **only the rows that were answered**, which is what makes `⬅` safe: leaving
  half way reports `๑๒ / ๕๐ ข้อ` instead of throwing the work away. `game.reason` `quit` vs
  `done` picks the medal and title.
- The record (`mow_best`) only moves on a finished full sheet — `🔁 ทบทวนเฉพาะข้อที่ผิด` replays
  the missed items as a short sheet of its own, and 6 out of 6 is not a better score than 44.
- The start screen collects ชื่อจริง / เลขที่ / ห้อง, refuses to start until all three are
  filled (marking the first empty one), keeps them in `mow_who` so the child does not retype
  them, and prints them on the sheet and on the results like a real worksheet header.
- The logo is `✓`, a text glyph rather than a colour emoji, so unlike every other game's
  favicon it carries no colour of its own: it needs the green plate in the favicon SVG and
  `.mascot.tick{color:#fff}` on the start screen, or it renders near-black on a dark tab and
  on the purple gradient. The same goes for any other dingbat used as a logo.
- The music is the synthesised stack the other games use, but the loop is eight bars rather
  than two: sixteenths over I–vi–IV–V twice, with bass, a marimba arpeggio off the chord, a
  pentatonic melody that changes every bar, chord stabs, `shaker()` noise bursts and `kick()`.
  Bar 7 drops the drums and bar 8 answers with a run, so it takes 16 seconds to come back
  round — this page has no timer and a child may sit on it for ten minutes, and a two-second
  loop under that is unbearable. `MEL` is indexed from 1 into `PENTA` because 0 means rest,
  and about 63% rests is what keeps six layers from turning into mush. The whole bus sits at
  `MUSVOL`; raise a single voice's gain rather than that if something needs to come forward.
- Persisted keys: `mow_best`, `mow_who`, `mow_sound`, `mow_music`.

## Architecture of วิ่งหาคำตอบ (Minus Dash)

`bcc185-global/minus-dash/index.html` — a subtraction question sits at the top, numbered
bubbles are scattered over a grass field, and the child runs a little sprout into the bubble
with the right answer while dodging purple spiky balls. 10 questions, 3 hearts, no clock.
Three levels: within 10, within 20, and borrowing (1-teen minus a digit bigger than its units).

- Like Jungle Vowel it is a **canvas** game: `#cv` is full screen, the HUD sits above it with
  `pointer-events:none` apart from its buttons, and everything lives inside the field rect `F`,
  which `layout()` puts under the HUD. `R` (bubble, player, spiky-ball radii) and `SPEED` all
  scale from `F`, so the game plays the same on a phone and a laptop. A resize mid-game maps
  every entity from the old `F` to the new one rather than restarting.
- `makeQuestion()` picks operands first and derives the result, `b >= 1`, so answers stay
  inside `0..max`. `buildChoices()` takes a **random** four of ±1..±3 (plus, half the time,
  `a + b`, the "added instead" slip) — taking ±1 and ±2 every time would leave the answer
  as the middle value of five, which a child spots quickly.
- `placeBubbles()` places the answer first and keeps it at least a quarter of the field's
  diagonal from the runner, so the answer is never one step away.
- Steering: arrows/WASD, or a finger — tap sets a spot to run to, holding and dragging
  follows the finger. Keys win over a finger.
- The answer bubble counts on any touch; a wrong one only on a real bump (a smaller hit
  circle), so grazing one on the way past is free. A bump bounces the runner back, stamps the
  bubble ✗, and costs that question its first-try score (10 + streak bonus, else 5). After
  two wrong bumps, or 25 s on one question, the answer bubble glows.
- A spiky ball costs a heart, knocks the runner away and blinks it for 1.8 s. After a correct
  answer the runner is also safe for the pause before the next question.
- Persisted keys: `md_best_<level id>`, `md_sound`, `md_music`.

## Architecture of 汉语赛车 (Chinese Racer)

`bcc185-global/chinese-race/index.html` — a two-lane race against Claude. A Chinese question
appears, three Chinese sentences are offered, and a right answer drives the child's car
forward while Claude's rolls on by itself. First to the chequered strip wins.

- `BANK` is `[question, pinyin, Thai, right answer, distractor 1, distractor 2]` and the
  teaching point is **not** vocabulary, it is the person shift between a question and its
  reply. So **distractor 1 is always the right sentence with the wrong person** (你↔我,
  她↔我, 他们↔我们) or the wrong time word (今天↔明天↔昨天) — whichever the question turns
  on — and distractor 2 is a well-formed sentence answering some *other* question, so
  "which one looks like Chinese" is not a strategy either. A check on the data should find
  distractor 1 around 0.8 similar to the answer and distractor 2 around 0.65.
- Exactly one choice must be a valid reply. Open questions (`谁的书？`, `你爱爸爸还是妈妈？`)
  have no single right answer and are kept out. Where the reply states a fact the child
  cannot know — a name, a date — the item still grades, because the other two choices are
  not valid replies to that question whatever the fact is.
- The start screen picks the race length (10 / 20 / 30 ข้อ, default 20) and the pace, and the
  pace is **per question** (`data-sec` 14 / 10 / 7), not a total: a fixed total would make 10
  questions a stroll and 30 unwinnable. `G.aiMs = G.need × secPick × 1000`, so the two rows
  are independent and `#playInfo` prints what they add up to.
- The race is distance, not questions: `G.me` and `G.ai` are 0..100. A right answer adds
  `G.step` (100/`G.need`), and every `TURBO_EVERY`-th in a row adds `G.step * TURBO_SHARE` on
  top, so a clean run finishes about a sixth early whatever the length. That bonus has to be
  derived from `G.step` — a constant one is half a step at 12 questions but a step and a half
  at 30, which would let turbos alone win the race. Claude is pure clock —
  `G.ai = elapsed / G.aiMs * 100`. A wrong answer costs no distance; it costs `STALL` ms of
  spinning, which is distance to Claude because his clock never stops.
- `place()` maps 0..100 onto 16%..90% of the lane. Not 0..100%: the left end is where the
  name labels sit and the right end is the chequered finish strip, so a car at "100" has to
  land on the strip rather than the edge of the screen.
- The countdown runs before `G.startedAt` is set, so Claude does not gain three seconds on a
  child who is still reading. `loop()` checks the player's position **first**, so a dead heat
  is a win for the child.
- The lead chip needs a dead band (±3) around level. Claude is ahead by a hair's breadth on
  the very first frame, and a game that says ตามหลัง 😣 before the child has read anything is
  simply unkind.
- `🔁 ซ้อมเฉพาะข้อที่ผิด` sets `G.source` to the missed questions and `G.need` to how many
  there are (`Math.min(needPick, G.source.length)`, so a 20-question choice cannot stretch a
  3-question practice round). `nextQ()` refills the pool **from `G.source`**, not
  from `BANK` — refilling from the bank turns a one-question practice round into a full race against a one-question
  finish line. The record is only written for a won full race (`G.full`), so a practice round
  cannot set one.
- Speech mirrors the other Chinese games: `speakZh()` picks a `zh*` voice and reads the
  question on arrival, the 🔊 repeats it, and a miss reads the correct sentence back. Phones
  without a Chinese voice just stay quiet.
- Persisted keys: `cnr_best_<need>_<sec>` (best winning time per length and pace — a 10-ข้อ
  win is not comparable with a 30-ข้อ one, so they do not share a record), `cnr_sound`,
  `cnr_music`.

## Architecture of โยนบอลหาเลข (Number Toss)

`number-toss-app/` — a standalone **Android app**, not a hub game: it has no card in
`bcc185-global/index.html` and no `← All games` link. `index.html` is the whole game and still
opens in a browser for previewing; `android/` wraps it in a WebView.

- `android/build.sh <keystore> <out.apk>` builds with Ubuntu packages only (listed in the
  script), no Gradle or Google SDK. The keystore is created if missing and must never be
  committed; an update only installs over the old app when signed with the same one. Raise
  `versionCode` in the manifest for every release.
- WebView has no `speechSynthesis`, so `speak()` / `hush()` use the `AndroidApp` bridge to the
  phone's own text-to-speech. `window.appBack()` decides what the back button does.

The child types their **own** + or − problem, presses
Enter, types the answer, presses Enter, and a ball flies to that number on the board. 10
problems, no clock, no lives. Boards are 0–10, 0–20 and 0–100.

- `press(k)` is the single input path for the on-screen pad and a real keyboard. `Q` holds the
  strings on screen; `Q.asked` splits typing the problem from typing the answer.
- The ball always goes to the number that was **typed**, right or wrong — seeing where a wrong
  answer lands is the feedback. A miss says มากไป / น้อยไป; the second one makes the answer glow.
- One number with no operator, then Enter, just throws at that number (`landFree`, no score).
- `enter()` refuses negative results, results off the board and repeats (`G.seen`), so one easy
  problem cannot be replayed ten times. 🎲 `dice()` makes a problem for a child who is stuck.
- `G.id` changes on every start and exit; `animate()` and the after-answer timer check it, so
  leaving mid-throw cannot touch the next game.
- `layout()` picks the column count that gives the biggest tiles; 0–100 is fixed at ten across
  so the tens line up, with 100 on a row of its own.
- Persisted keys: `nt_best_<level id>` (full games only), `nt_sound`, `nt_music`.

## Adding a game

Add a card to the `projects` array in `bcc185-global/index.html` and create `bcc185-global/<slug>/index.html`. Match the existing look: gradient `#6a4cff → #00c9c9`, white rounded cards with a hard `box-shadow` offset that collapses on `:active`, `Baloo 2 / Comic Sans MS` stack, emoji `data:image/svg+xml` favicon.

Every game needs a way back to the hub at `../`: a `← All games` link on the start overlay, plus a `⬅` in the top bar on whatever screen is that game's own home (where the 🏠 button has nothing to return to).

To add a mini game inside Color & Count Quest: write `startX()` that renders one round and calls `advance(startX)`, then register it in both `MODES` and `START`.

## Commits

Plain imperative subject, no Conventional Commits prefix ("Add a clock to the school icon", "Fix Spell It layout: slots wrapping off-screen"). Body explains what was wrong and what the fix draws/does, in prose.
