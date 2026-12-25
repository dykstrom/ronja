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


## Building from Source

To build Ronja yourself, you need JDK 25 or later, and Maven 3.9.0 or later:

    mvn package

This writes the archive for your platform to the `target` folder.

On Ubuntu and other Linux distributions, note that:

* The Maven package may be too old. Ubuntu 24.04 has Maven 3.8.7. If so,
  install a newer version from the [Maven website](https://maven.apache.org/download.cgi).
* The build needs the program `objcopy`. If it is missing, install the
  package `binutils`.


## Log Files

Ronja writes its log file `ronja.log` to a folder of your own, so that
`<ronja_home>` can be a folder you cannot write to, such as `/usr/local`:

* Linux and macOS: `~/.local/state/ronja`, or `$XDG_STATE_HOME/ronja` if
  you have set `XDG_STATE_HOME`
* Windows: `%LOCALAPPDATA%\Ronja`

If you turn on the game log in `ronja.properties`, Ronja writes it to the
same folder. When you start Ronja in a terminal on Linux or macOS, it
prints the folder on a line that starts with `# Log folder`.


## Opening Book

Ronja plays the first moves of a game from its own opening book, `book.csv`.
To make Ronja think about every move instead, turn off the engine option
`OwnBook` in your chess GUI. The option is on by default. See
[Installation](INSTALLATION.md) for how to add Ronja to your GUI.


## Description

Ronja is written entirely in Java, and has its own opening book.
It implements a few of the commonly seen features of chess engines:

* Iterative deepening
* Alpha-beta pruning
* Move ordering

Ronja is designed in an object-oriented way, with classes representing 
positions, and other entities. This makes the engine rather slow, and
so may be changed in the future.
