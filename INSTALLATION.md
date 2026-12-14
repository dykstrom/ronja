# Installation

Download the archive for your platform from the GitHub
[releases page](https://github.com/dykstrom/ronja/releases). The archive
name ends with your operating system and architecture, for example
`ronja-0.10.0-windows-x86_64.zip` or `ronja-0.10.0-macos-arm64.tar.gz`.

Unpack the archive into a directory of your choice. This creates a folder
named after the version, such as `ronja-0.10.0`, which holds the launcher
and a Java runtime. Let's call this folder `<ronja_home>`. For example, if
you unpack the archive into `C:\Chess`, `<ronja_home>` is
`C:\Chess\ronja-0.10.0`.

Then add Ronja to your chess GUI, as described below. In each example,
replace `<ronja_home>` with the full path to the folder. If the path
contains spaces, put it in double quotes.

Keep the files in `<ronja_home>` together. To start Ronja from somewhere
else, use the full path to the launcher, or a symbolic link to it, but do
not move or copy the launcher out of the folder.


## XBoard

XBoard reads the list of engines from its resource file `.xboardrc` in
your home directory. Find the option `-firstChessProgramNames` in the file,
and add a line like the following to the list of chess programs:

    "Ronja" -fcp ./ronja -fd <ronja_home>

The next time you start XBoard, Ronja is in the list of engines. If
`.xboardrc` does not exist, or has no `-firstChessProgramNames` option, you
can instead load Ronja with Engine | Load First Engine... In the dialog,
enter `<ronja_home>` as the engine directory and `./ronja` as the engine
command, leave UCI unchecked, and check the box that adds the engine to the
list.


## WinBoard

WinBoard reads the list of engines from its settings file `winboard.ini`.
Depending on how you installed WinBoard, the file is in the WinBoard
folder, or in a WinBoard folder under `AppData\Roaming` in your home
directory. Find the option `/firstChessProgramNames` in the file, and add
a line like the following to the list of chess programs:

    "Ronja" -fcp ronja.bat -fd <ronja_home>

The next time you start WinBoard, Ronja is in the list of engines. You can
also load Ronja without editing the file, with Engine | Load First
Engine... In the dialog, enter `<ronja_home>` as the engine directory and
`ronja.bat` as the engine command, leave UCI unchecked, and check the box
that adds the engine to the list.


## Arena

Arena runs on Windows. Go to Engines | Install New Engine... In the dialog
that appears, navigate to `<ronja_home>` and select `ronja.bat`. If the
dialog lists only `.exe` files, change the file type so that it shows
`.bat` files, or all files. In the next dialog, set the type of the engine
to Winboard. That's it!


## Cute Chess

### The GUI

In Cute Chess, go to Tools | Settings, and select the Engines tab.
Click the button that adds a new engine, and fill in the dialog:

* Name: `Ronja`
* Command: `./ronja` on Linux and macOS, or `ronja.bat` on Windows
* Working Directory: `<ronja_home>`
* Protocol: `xboard`

### The Command Line

With `cutechess-cli`, give Ronja's command, folder, and protocol in the
`-engine` option. This plays ten games between Ronja and another engine,
with a time control of 40 moves in 60 seconds:

    cutechess-cli -engine cmd=./ronja dir=<ronja_home> proto=xboard \
                  -engine cmd=<other_engine> proto=uci \
                  -each tc=40/60 -rounds 10

On Windows, use `cmd=ronja.bat` instead.

If you added Ronja in the Cute Chess GUI, you can refer to it by name
instead:

    cutechess-cli -engine conf=Ronja -engine conf=<other_engine> -each tc=40/60 -rounds 10


## Troubleshooting

If the GUI cannot start Ronja, start the launcher in a terminal, from
`<ronja_home>`. Ronja prints a few lines that start with `#`, among them
the folder of its log file. Type `quit` to stop it. The log file
`ronja.log` in that folder may say what went wrong. See
[Log Files](README.md#log-files) in the README.
