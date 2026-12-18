; Установщик программы «Лизинг станков «График»»
; Сборка: ISCC.exe setup.iss  ->  в этой же папке появляется Setup.exe

[Setup]
AppName=Лизинг станков «График»
AppVersion=1.0
AppPublisher=Лизинг станков «График»
DefaultDirName={autopf}\Лизинг станков График
DefaultGroupName=Лизинг станков «График»
OutputBaseFilename=Setup
OutputDir=.
SetupIconFile=icon.ico
Compression=lzma2
SolidCompression=yes
PrivilegesRequired=lowest
WizardStyle=modern
DisableProgramGroupPage=yes

[Languages]
Name: "russian"; MessagesFile: "compiler:Languages\Russian.isl"

[Files]
Source: "..\Программа\Лизинг\*"; DestDir: "{app}"; Flags: recursesubdirs createallsubdirs ignoreversion

[Icons]
Name: "{autodesktop}\Лизинг станков «График»"; Filename: "{app}\Лизинг.exe"
Name: "{group}\Лизинг станков «График»"; Filename: "{app}\Лизинг.exe"
Name: "{group}\Удалить программу"; Filename: "{uninstallexe}"
