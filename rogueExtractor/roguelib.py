import os
import shlex
import sys
import py7zr
import shutil
import tempfile
import argparse
import platform
import subprocess
from pathlib import Path

# This is a python script that handles large tasks and a few common variables for the rogue installer. The main script handles UI. This script is supposed to work on Linux, Windows, and macOS.
# devNote: rewrite the script with less sys.exit forces, and rewrite it in a modular way to make it function well with the UI.
# devNote: please don't be stupid, farlax- look at all of the possible file write errors that can happen and create compromises. look at all the error possibilities and fix em.
# devNote: don't forget to add comments explaining the code
# devNote: don't forget to fix the bundle paths.
# What are you? AN IDIOT SANDWICH, CHEF.
# Move all of baseDir operations into another folder?

baseDir = Path(__file__).parent
homeDir = Path.home()
localInstall = True
OS = platform.system()
clientDir = homeDir / "Rogue Client"
aliasDir = homeDir / "Applications"
Path(homeDir/".roguetmp").mkdir(exist_ok=True)
rogueTmp = Path(tempfile.mkdtemp(prefix="rogue-", dir=Path(homeDir/".roguetmp")))

# Arguments
if __name__ == "__main__":
    argparser = argparse.ArgumentParser(prog="roguelib")
    argparser.add_argument("--makeBundle", "-mb", action="store_true", help="Builds a compressed bundle with 7z.")
    argparser.add_argument("--globalInstall", "-gi", action="store_true", help="Installs Rogue Client globally.")
    arguments = argparser.parse_args()

    if arguments.globalInstall:
        localInstall = False
        if OS != "Windows" and os.geteuid() != 0:
            print("You must run with root privileges to install globally. Rerun this script with sudo, young sprout.")
            shutil.rmtree(rogueTmp, ignore_errors=True)
            sys.exit(0)

# OS Path logic
if OS == "Windows":
    if localInstall:
        localAppData = Path(os.environ["LOCALAPPDATA"])
        appData = Path(os.environ["APPDATA"])
        clientDir = localAppData / "Programs" / "Rogue Client"
        aliasDir = appData / "Microsoft" / "Windows" / "Start Menu" / "Programs"
    else:
        programFiles = Path(os.environ["PROGRAMFILES"])
        programData = Path(os.environ["PROGRAMDATA"])
        clientDir = programFiles / "Rogue Client"
        aliasDir = programData / "Microsoft" / "Windows" / "Start Menu" / "Programs"
if OS == "Linux":
    if localInstall:
        clientDir = homeDir / ".local" / "share" / "Rogue Client"
        aliasDir = homeDir / ".local" / "share" / "applications"
    else:
        clientDir = Path("/opt") / "Rogue Client"
        aliasDir = Path("/usr") / "local" / "share" / "applications"
if OS == "Darwin":
    if localInstall:
        clientDir = homeDir / "Applications" / "Rogue Client"
        aliasDir = homeDir / "Applications"
    else:
        clientDir = Path("/Applications") / "Rogue Client"
        aliasDir = Path("/Applications")

if getattr(sys, 'frozen', False):
    baseDir = Path(sys.executable).parent


def main():
    if OS == "Darwin":
        print("MacOS isn't officially supported. Proceeding anyway.")
    print("Roguelib initialized. Arguments: " + str(arguments))
    abort = input("Enter anything to abort the script, 1 to proceed.\n")
    if abort != "1":
        print("Aborting.")
        shutil.rmtree(rogueTmp, ignore_errors=True)
        sys.exit(0)
    else:
        print("Continuing...")
    try:
        if arguments.makeBundle:
            makeBundle()
            return
        extractBundle()
        deployRogue()
    finally:
        shutil.rmtree(rogueTmp, ignore_errors=True)

def extractBundle():
    outPath = rogueTmp
    bundlePath = rogueTmp / "Rogue Bundle.bundol"
    bundlePath = baseDir / "Rogue Bundle.bundol"
    if not outPath.is_dir(): os.mkdir(outPath) # MUST be made earlier in the script during download, or else- obviously, there won't be a bundol in there, dumass.
    if Path(outPath / "Rogue Bundle").is_dir():
        print("An extracted bundle exists. Removing the bundle.")
        shutil.rmtree(outPath / "Rogue Bundle")
    if bundlePath.is_file():
        size = bundlePath.stat().st_size
        zipDest = rogueTmp / "Rogue Bundle.7z"
        with open(bundlePath, "rb") as bundle, open(zipDest, "wb") as out:
            bundle.seek(size - 32)
            header = bundle.read(32)
            out.write(header)
            bundle.seek(0)
            remaining = size - 32
            while remaining > 0:
                chunk = bundle.read(min(1024*1024, remaining))
                if not chunk:
                    break
                out.write(chunk)
                remaining -= len(chunk)
        with py7zr.SevenZipFile(zipDest) as archive:
            archive.extractall(outPath)
    else:
        print("The bundle's missing, and the extraction can't continue. \n Aborting.")
        sys.exit(0)


def deployRogue():
    extractedBundle = rogueTmp / "Rogue Bundle"
    jar = extractedBundle / "RogueClient.jar"
    pngIcon = extractedBundle / "rogue-launch.png"
    icoIcon = extractedBundle / "rogue-launch.ico"
    libs = extractedBundle / "libs"
    clientJar = clientDir / "RogueClient.jar"
    clientpngIcon = clientDir / "rogue-launch.png"
    clienticoIcon = clientDir / "rogue-launch.ico"
    clientLibs = clientDir / "libs"
    modules = "javafx.controls,javafx.fxml,javafx.media,javafx.swing"
    java = getJava()
    if libs.is_dir():
        classPath = os.pathsep.join([
            str(clientJar),
            str(clientLibs / "*")
        ])
    else:
        classPath = str(clientJar)
    launchCmd = [java, "--module-path", clientLibs, "--add-modules", modules, "-cp", classPath , "com.rogueclient.Main"]
    if not extractedBundle.exists():
        print("The bundle's missing, the extraction cannot continue. \n Aborting.")
        sys.exit(0)
    if not jar.exists():
        print("The required RogueClient.jar missing! \n Aborting.")
        sys.exit(0)
    clientDir.mkdir(parents=True, exist_ok=True)
    shutil.copy(jar, clientDir)
    if OS == "Windows":
        if icoIcon.exists(): shutil.copy(icoIcon, clientDir)
        else: print("Icon not found")
    else:
        if pngIcon.exists(): shutil.copy(pngIcon, clientDir)
        else: print("Icon not found")
    if libs.is_dir(): shutil.copytree(libs, clientLibs, dirs_exist_ok=True)
    else: print("Dependencies not found")
    if OS == "Windows" and icoIcon.exists():
        createShortcut(launchCmd, clienticoIcon)
    elif pngIcon.exists():
        createShortcut(launchCmd, clientpngIcon)
    else:
        createShortcut(launchCmd)

def getJava():
    # javaFindCmd = "/usr/libexec/java_home -V" - macos
    if OS == "Windows":
        java = shutil.which("javaw")
        return java
    if OS == "Linux":
        java = shutil.which("java")
        return java
    if OS == "Darwin":
        java = subprocess.run(["/usr/libexec/java_home -V"]) #-issue searcher flagged
        return java
    else:
        print("Unknown OS!")
        sys.exit(0)

def createShortcut(cmd, icon = None):
    cmd = [str(a) for a in cmd]
    if OS == "Windows":
        import win32com.client
        import pywintypes
        shell = win32com.client.Dispatch("WScript.Shell")
        desktopDir = Path(shell.SpecialFolders("Desktop" if localInstall else "AllUsersDesktop"))
        aliasDir.mkdir(parents=True, exist_ok=True)
        desktopDir.mkdir(parents=True, exist_ok=True)
        f0 = desktopDir / "Rogue Client.lnk"
        f1 = aliasDir / "Rogue Client.lnk"
        if f0.exists(): os.remove(f0)
        if f1.exists(): os.remove(f1)
        link0 = shell.CreateShortcut(str(f0))
        link1 = shell.CreateShortcut(str(f1))
        link0.TargetPath, link1.TargetPath =  cmd[0]
        link0.Arguments, link1.Arguments = subprocess.list2cmdline(cmd[1:])
        link0.WorkingDirectory, link1.WorkingDirectory = str(clientDir)
        link0.Description, link1.Description = "Rogue Client"
        if icon.exists and icon is not None:
            link0.IconLocation, link1.IconLocation = str(icon)
        link0.Save()
        link1.Save()

    if OS == "Darwin":
        app = aliasDir / "Rogue Client.app"
        if app.exists():
            shutil.rmtree(app)
        macOSDir = app / "Contents" / "MacOS"
        resourceDir = app / "Contents" / "Resources"
        macOSDir.mkdir(parents=True)
        resourceDir.mkdir(parents=True)
        launcher = macOSDir / "launcher"
        launcher.write_text(f"#!/bin/sh\ncd {shlex.quote(str(clientDir))}\nexec {shlex.join(cmd)}\n")
        launcher.chmod(0o755)
        plist = {
            "CFBundleName": "Rogue Client",
            "CFBundleDisplayName": "Rogue Client",
            "CFBundleIdentifier": "com.rogueclient.launcher",
            "CFBundleVersion": "1.0",
            "CFBundleShortVersionString": "1.0",
            "CFBundleExecutable": "launcher",
            "CFBundlePackageType": "APPL",
        }
        if icon.exists():
            icns = resourceDir / "icon.icns"
            r = subprocess.run(["sips", "-s", "format", "icns", str(icon), "--out", str(icns)])
            if r.returncode == 0 and icns.exists():
                plist["CFBundleIconFile"] = "icon"
    if OS == "Linux":
       lines = [
           "[Desktop Entry]",
           "Type=Application",
           "Name=Rogue Client",
           "Comment=Open Rogue Client",
           f"Exec={' '.join(_desktopQuote(a) for a in cmd)}",
           "Terminal=false",
           "Categories=Game;",
       ]
       if icon is not None and icon.exists():
           lines.append(f"Icon={icon}")
       content = "\n".join(lines) + "\n"

       aliasDir.mkdir(parents=True, exist_ok=True)
       f = aliasDir / "rogue-client.desktop"
       if f.exists():
           os.remove(f)
       f.write_text(content, encoding="utf-8")
       f.chmod(0o755)



def _desktopQuote(arg):
    # im going to be honest, i copypasted this, cause what the heck is this ;-;
    for c in '\\"`$':
        arg = arg.replace(c, "\\" + c)
    return '"' + arg.replace("\\", "\\\\").replace("%", "%%") + '"'

def makeBundle():
    bundleFolders = ["libs"]
    bundleFiles = ["RogueClient.jar", "rogue-launch.png", "rogue-launch.ico"]
    bundleOut = baseDir / "Rogue Bundle.bundol"
    bundleFolder = baseDir / "Rogue Bundle"
    if bundleOut.exists():
        print("An output bundle already exists. Remove it before building another. \n Aborting.")
        sys.exit(0)
    if bundleFolder.is_dir():
        for folder in bundleFolders:
            if not (bundleFolder / folder).exists():
                print(f"The bundle is missing the optional {folder} folder.")
        for file in bundleFiles:
            if not (bundleFolder / file).exists():
                if file == "RogueClient.jar":
                    print("RogueClient.jar is required to build the bundle. It's missing. \n Aborting.")
                    sys.exit(0)
                else:
                    print(f"The bundle is missing the optional {file} file.")
        print("Making the compressed bundle...")
        tempArchive = Path(rogueTmp) / "Rogue Bundle.7z"
        with py7zr.SevenZipFile(tempArchive, "w") as archive:
            archive.writeall(bundleFolder, arcname="Rogue Bundle")
        print("Compression finished, writing the final bundle file.")
        bundlePiece = bundleOut.with_suffix(".part")
        try:
            with open(tempArchive, "rb") as src, open(bundlePiece, "wb") as dist:
                header = src.read(32)
                shutil.copyfileobj(src, dist)
                dist.write(header)
            bundlePiece.replace(bundleOut)
        except BaseException:
            bundlePiece.unlink(missing_ok=True)
            raise
        print(f"Bundle created: {bundleOut}")
    else:
        print("Bundle directory missing. Place a bundle directory beside this script before building. \n Aborting.")
        sys.exit(0)

# Returns a formatted string that points to assets/resources.
def getResourcePath(relativePath):
    # Checks if this is running as an executable or a plain py file
    if getattr(sys, 'frozen', False):
        basePath = Path(getattr(sys, "_MEIPASS"))
    else:
        basePath = Path(__file__).parent

    path = basePath / "resources" / relativePath
    if not path.exists():
        raise FileNotFoundError(f"Resource fetch failed! Missing resource: {relativePath}")
    else:
        return path

# Lets people install rogue via the terminal by calling roguelib.
if __name__ == "__main__":
    print("DISCLAIMER : This wasn't called by rogueinstaller.py, so the UI won't manage this script.")
    main()
