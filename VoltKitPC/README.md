# VoltKit PC

Windows companion for the VoltKit Android app (remote control over Wi-Fi and ADB helper).

- `VoltKitPC.cs` — WinForms + WebView2 host: settings, LAN discovery (UDP 47891), remote terminal (TCP 47890), ADB helper (downloads platform-tools on request).
- `index.html` — interface (tabs: Devices, Terminal, USB/ADB, Settings, Guide; EN/RU, system/light/dark theme, user agreement).

## Run

Requires the Microsoft Edge **WebView2 Runtime** and these DLLs next to the EXE:
`Microsoft.Web.WebView2.Core.dll`, `Microsoft.Web.WebView2.WinForms.dll`, `WebView2Loader.dll`.

## Build

```powershell
$csc = "%WINDIR%\Microsoft.NET\Framework64\v4.0.30319\csc.exe"
& $csc /nologo /target:winexe /out:VoltKitPC.exe /resource:index.html `
  /r:System.dll /r:System.Drawing.dll /r:System.Windows.Forms.dll `
  /r:System.Web.Extensions.dll /r:System.Net.Http.dll `
  /r:System.IO.Compression.dll /r:System.IO.Compression.FileSystem.dll `
  /r:Microsoft.Web.WebView2.Core.dll /r:Microsoft.Web.WebView2.WinForms.dll `
  VoltKitPC.cs
```

## Disclaimer

The program is provided as is, without any warranty. The author is not responsible for any consequences caused by its use. Everything you do is at your own risk.
