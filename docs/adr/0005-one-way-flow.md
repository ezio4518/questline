# 5. A ViewModel for each screen, and one door for changes

**Status:** In use. Claude's choice, open for a veto in the review.

## Context

The app, the edge panel and notifications change the same tasks. A push has to count the same from everywhere.

## Options

| Option | Why, or why not |
|---|---|
| **ViewModel, state down, commands up** | Every change is a `Command` that `decide()` turns into effects. One place to test |
| Each screen writes to the repository | The push count and Undo would be written several times |
| A framework for MVI | One more library for what a sealed class does |

The bold one is the choice.

## What follows

- A change that isn't a command doesn't exist. A new action starts in `core:rules`
