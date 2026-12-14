# Ronja

<div style="text-align: left">

[![Build Status](https://github.com/dykstrom/ronja/actions/workflows/maven.yml/badge.svg)](https://github.com/dykstrom/ronja/actions/workflows/maven.yml)
[![Open Issues](https://img.shields.io/github/issues/dykstrom/ronja)](https://github.com/dykstrom/ronja/issues)
[![Latest Release](https://img.shields.io/github/v/release/dykstrom/ronja?display_name=release)](https://github.com/dykstrom/ronja/releases)
![Downloads](https://img.shields.io/github/downloads/dykstrom/ronja/total)
![License](https://img.shields.io/github/license/dykstrom/ronja)
![Top Language](https://img.shields.io/github/languages/top/dykstrom/ronja)
[![Build with: JDK 25+](https://img.shields.io/badge/Build_with-JDK_25+-blue.svg)](https://adoptium.net)

</div>

An XBoard/WinBoard chess engine written in Java.


## System Requirements

Ronja is a chess engine. It provides  only a simple, character based user 
interface. It is highly recommended that you run it from a chess GUI like 
[XBoard/WinBoard](https://www.gnu.org/software/xboard) or
[Arena](http://www.playwitharena.de).

Ronja runs on these platforms:

* Linux on x86_64 and arm64
* macOS on x86_64 and arm64
* Windows on x86_64 and arm64

Running a version older than 0.10.0? See [Old Versions](OLD_VERSIONS.md).


## Installation

Download the archive for your platform from the GitHub
[releases page](https://github.com/dykstrom/ronja/releases), and unpack
it into a directory of your choice. Then add Ronja to your chess GUI.
See [Installation](INSTALLATION.md) for the steps for XBoard, WinBoard,
Arena, and Cute Chess.


## Log Files

Ronja writes its log file `ronja.log` to a folder of your own, so that
`<ronja_home>` can be a folder you cannot write to, such as `/usr/local`:

* Linux and macOS: `~/.local/state/ronja`, or `$XDG_STATE_HOME/ronja` if
  you have set `XDG_STATE_HOME`
* Windows: `%LOCALAPPDATA%\Ronja`

If you turn on the game log in `ronja.properties`, Ronja writes it to the
same folder. When you start Ronja in a terminal, it prints the folder on a
line that starts with `# Log folder`.


## Opening Book

Ronja plays the first moves of a game from its own opening book, `book.csv`.
To make Ronja think about every move instead, turn off the engine option
`OwnBook` in your chess GUI. The option is on by default. See
[Installation](INSTALLATION.md) for how to add Ronja to your GUI.

### XBoard and WinBoard

Choose Engine | Engine #1 Settings... (or #2 if Ronja plays second), untick
`OwnBook`, and press OK. To turn the book off every time Ronja starts, add
`-firstOptions "OwnBook=0"` to Ronja's line in the list of chess programs.
In XBoard, the line becomes:

    "Ronja" -fcp ./ronja -fd <ronja_home> -firstOptions "OwnBook=0"

In WinBoard, it becomes:

    "Ronja" -fcp ronja.bat -fd <ronja_home> -firstOptions "OwnBook=0"

### Arena

Arena sets `OwnBook` for all engines at once. Go to Engines | Manage... and
open the UCI tab. Untick "Engines use their own book" to turn the book off.
To set it for Ronja alone, untick "Common 'own book' setting" instead, and
then set `OwnBook` in Ronja's own engine settings.

### Cute Chess

Choose Tools | Settings, open the Engines tab, select Ronja, and press
Configure. On the Advanced tab, untick `OwnBook`. If you added Ronja
before version 0.11.0, press Detect first, so that the option shows up.

With `cutechess-cli`, add `option.OwnBook=false` to Ronja's `-engine`
option, for example:

    cutechess-cli -engine conf=Ronja option.OwnBook=false -engine conf=<other_engine> -each tc=40/60 -rounds 10

or, if you give Ronja's command instead of its name:

    cutechess-cli -engine cmd=./ronja dir=<ronja_home> proto=xboard option.OwnBook=false \
                  -engine cmd=<other_engine> proto=uci \
                  -each tc=40/60 -rounds 10


## Description

Ronja is written entirely in Java, and has its 
own opening book. It implements a few of the commonly seen features of 
chess engines:

* Iterative deepening
* Alpha-beta pruning
* Move ordering

Ronja is designed in an object-oriented way, with classes representing 
positions, and other entities. This makes the engine rather slow, and
so may be changed in the future.
