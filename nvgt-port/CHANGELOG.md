# Changelog

## 1.0, December 2026

First Windows release.

- The whole game loop: eight production sites, forty-eight products, recipes and ingredients,
  storage, selling in the city, five boost slots, the princess, the estate, treasure chests,
  quests and ascension.
- The balance is the Android port's, value for value, including the numbers it marks PLACEHOLDER
  (the storage price curve, the automation length, the boost cost and duration, the princess
  numbers, the estate gold multiplier, the chest timers and the reroll and boost base costs).
- Every screen is one spoken list: up and down move, enter acts, escape goes back. The header of
  each screen is read on entry, and each row is read as you pass it.
- Speech goes through NVDA, JAWS, ZDSR or any other screen reader that NVGT can see, and through
  the built in voice when no screen reader is running. With no sound output device the game still
  speaks everything; sounds are simply left out.
- Saves are plain text beside the executable, written on exit and every minute, and read back at
  start.
- One deliberate change from the Android port: rerolling a quest there only changed the sentence it
  read out, while progress still counted the original product. Here a rerolled quest really does
  ask for the new product, and it starts counting from zero at the moment of the reroll. The
  reward and the step stay the same, so the balance is unchanged.
- Numbers are spoken in full: thousand, million, billion, trillion, never M, B or T.
