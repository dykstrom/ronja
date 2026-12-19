# Installation

Download the archive for your platform from the GitHub
[releases page](https://github.com/dykstrom/ronja/releases). The archive
name ends with your operating system and architecture, for example
`ronja-0.10.0-windows-x86_64.zip` or `ronja-0.10.0-macos-arm64.tar.gz`.

Unpack the archive into a directory of your choice. This creates a folder
named after the version, such as `ronja-0.10.0`, which holds the launcher
and a Java runtime. Let's call this folder `<ronja_home>`. For example, if
you unpack the archive into `C:\Chess`, `<ronja_home>` is
`C:\Chess\ronja-0.10.0`. Windows Explorer's Extract All adds a folder
named after the zip, so if you unpack it that way, `<ronja_home>` is
`C:\Chess\ronja-0.10.0-windows-x86_64\ronja-0.10.0` instead.

Then add Ronja to your chess GUI, as described below. In each example,
replace `<ronja_home>` with the full path to the folder. If the path
contains spaces, put it in double quotes.

Keep the files in `<ronja_home>` together. To start Ronja from somewhere
else, use the full path to the launcher, or a symbolic link to it, but do
not move or copy the launcher out of the folder.


## XBoard

XBoard reads the list of engines from its resource file `.xboardrc` in
your home directory. XBoard writes the file when it exits, so close XBoard
before you edit it. Find the option `-firstChessProgramNames` in the file,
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
directory. WinBoard writes the file when it exits, so close WinBoard
before you edit it. Find the option `/firstChessProgramNames` in the file,
and add a line like the following to the list of chess programs:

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

In Cute Chess, go to Tools | Settings, and select the Engines tab.
Click the `+` button to add a new engine, and fill in the dialog:

* Name: `Ronja`
* Command: `./ronja` on Linux and macOS, or `ronja.bat` on Windows
* Working Directory: `<ronja_home>`
* Protocol: `xboard`


## Troubleshooting

If the GUI cannot start Ronja, the log file `ronja.log` may say what went
wrong. See [Log Files](README.md#log-files) in the README for its folder.

On Linux and macOS, you can also start the launcher in a terminal, from
`<ronja_home>`. Ronja prints a few lines that start with `#`, among them
the folder of its log file. Type `quit` to stop it.

On Windows, the launcher prints nothing in a terminal, because it runs
Java without a console. Look for `ronja.log` in `%LOCALAPPDATA%\Ronja`
instead.
