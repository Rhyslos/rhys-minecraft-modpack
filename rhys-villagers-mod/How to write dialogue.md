# How to write dialogue

Everything villagers say is in [src/main/resources/data/rhys_villagers/dialogue](src/main/resources/data/rhys_villagers/dialogue). Each file is a topic, and you can change them right on GitHub (open a file and press the pencil). `hello.json` is what they say first.

## A topic

```json
{
  "lines": [
    {"says": ["Nice day.", "Hello there."]},
    {"when": {"job": "farmer", "weather": "rain"}, "says": ["Good for the crops, bad for my boots."]}
  ],
  "replies": [
    {"text": "Heard any rumours?", "topic": "rumour"},
    {"text": "Goodbye."}
  ]
}
```

- **lines:** what the villager can say. One is picked at random. The more a line is about this very moment, the more likely it is.
- **says:** one or more ways to say it.
- **when:** what has to be true. Leave it out if it always fits.
- **important:** put `"important": true` on a line to always pick it over the others when it fits.
- **replies:** what you can answer. `topic` is the file they go to next. Without it, the conversation ends.

## When

| Write | Can be |
| --- | --- |
| `job` | farmer, guard, archer, priest, blacksmith, cartographer, merchant, banker, hunter, innkeeper, fisher, shipwright, none |
| `tier` | 1, 2, 3, 4 (in quotes, like `"3"`) |
| `mood` | cheerful, grumpy, shy, proud |
| `feeling` | hated, disliked, neutral, liked, loved |
| `knows` | stranger, acquaintance (3 different days), friend (8 days) |
| `time` | morning, day, evening, night |
| `weather` | clear, rain, storm |
| `month` | spring, summer, fall, winter |
| `food` | low, enough, plenty |
| `coins` | none, some, many (what you carry) |
| `quest` | offer, waiting, ready, working |
| `rumour` | here, close, some_way, far |
| `atlas` | no, one, several (different atlases you carry) |
| `linking` | yes, no (whether the server lets atlases be linked) |
| `child`, `raid`, `attacked`, `hamlet`, `hurt` | yes, no |
| `vacancy`, `building`, `learning` | a job or a building, or no |

Several choices go in a list: `"month": ["fall", "winter"]`. An exclamation mark means "not": `"job": "!guard"`.

## Words that are filled in

`{player}`, `{name}`, `{job}`, `{village}`, `{vacancy}`, `{building}`, `{learning}`, `{neighbour}`, `{neighbour_direction}`, `{neighbour_distance}`, `{rumour_job}`, `{rumour_place}`, and in quests `{quest_needs}`, `{quest_about}`, `{quest_coins}`, `{quest_amount}`, `{quest_done}`, `{quest_days}`, `{quest_price}`, `{quest_giver}`.

## Being remembered

A reply can have `"remember": "saved_my_cat"`. That villager never forgets it, and `"when": {"remembers": "saved_my_cat"}` works from then on. Add `"reputation": 2` or `-2` to change what the village thinks of you. It only counts the first time.

## Things to watch out for

- Every line except the last one in a list needs a comma after it.
- The build checks every file: that topics exist, that the words are spelled right and that everyone always has something to say. If something is wrong, it tells you which file.

Prices and what each job sells work the same way, in [trades](src/main/resources/data/rhys_villagers/trades).
