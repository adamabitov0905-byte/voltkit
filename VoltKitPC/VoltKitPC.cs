using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Reflection;
using System.Text;
using System.Threading.Tasks;
using System.Web.Script.Serialization;
using System.Windows.Forms;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace VoltKitPC
{
    public class MainForm : Form
    {
        private const int TcpPort = 47890;
        private const int UdpPort = 47891;
        private const string AdbZipUrl = "https://dl.google.com/android/repository/platform-tools-latest-windows.zip";

        private WebView2 webView;
        private readonly JavaScriptSerializer ser = new JavaScriptSerializer();
        private readonly object netLock = new object();
        private string settingsPath;
        private Dictionary<string, string> settings = new Dictionary<string, string>();
        private TcpClient client;
        private StreamReader reader;
        private StreamWriter writer;

        public MainForm()
        {
            Text = "VoltKit PC";
            ClientSize = new System.Drawing.Size(1080, 760);
            MinimumSize = new System.Drawing.Size(860, 620);
            StartPosition = FormStartPosition.CenterScreen;
            BackColor = System.Drawing.Color.FromArgb(15, 18, 23);

            string dir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "VoltKitPC");
            Directory.CreateDirectory(dir);
            settingsPath = Path.Combine(dir, "settings.txt");
            LoadSettings();

            webView = new WebView2();
            webView.Dock = DockStyle.Fill;
            Controls.Add(webView);
            Load += OnLoad;
            FormClosing += OnClosing;
        }

        private async void OnLoad(object sender, EventArgs e)
        {
            try
            {
                await webView.EnsureCoreWebView2Async(null);
            }
            catch (Exception ex)
            {
                MessageBox.Show("WebView2 Runtime is required. " + ex.Message, "VoltKit PC");
                Close();
                return;
            }
            webView.CoreWebView2.WebMessageReceived += OnWebMessage;
            webView.NavigateToString(LoadHtml());
        }

        private void OnClosing(object sender, FormClosingEventArgs e)
        {
            try { if (client != null) client.Close(); } catch { }
        }

        private string LoadHtml()
        {
            Assembly asm = Assembly.GetExecutingAssembly();
            using (Stream stream = asm.GetManifestResourceStream("index.html"))
            {
                if (stream == null) return "<html><body>index.html resource missing</body></html>";
                using (StreamReader r = new StreamReader(stream, Encoding.UTF8))
                {
                    return r.ReadToEnd();
                }
            }
        }

        private void OnWebMessage(object sender, CoreWebView2WebMessageReceivedEventArgs e)
        {
            Dictionary<string, object> msg;
            try
            {
                msg = ser.Deserialize<Dictionary<string, object>>(e.WebMessageAsJson);
            }
            catch
            {
                return;
            }
            if (msg == null) return;
            object a;
            string action = msg.TryGetValue("action", out a) ? Convert.ToString(a) : "";
            Task.Run(() => Handle(action, msg));
        }

        private void Reply(Dictionary<string, object> msg, Dictionary<string, object> resp)
        {
            object id;
            if (msg != null && msg.TryGetValue("id", out id)) resp["id"] = id;
            string json = ser.Serialize(resp);
            if (IsDisposed) return;
            BeginInvoke(new Action(() =>
            {
                try { webView.CoreWebView2.PostWebMessageAsJson(json); } catch { }
            }));
        }

        private void Broadcast(Dictionary<string, object> resp)
        {
            string json = ser.Serialize(resp);
            if (IsDisposed) return;
            BeginInvoke(new Action(() =>
            {
                try { webView.CoreWebView2.PostWebMessageAsJson(json); } catch { }
            }));
        }

        private void BroadcastMessage(string action, string text)
        {
            Dictionary<string, object> m = new Dictionary<string, object>();
            m["action"] = action;
            m["message"] = text;
            Broadcast(m);
        }

        private void Handle(string action, Dictionary<string, object> msg)
        {
            try
            {
                switch (action)
                {
                    case "init":
                        {
                            Dictionary<string, object> s = new Dictionary<string, object>();
                            s["theme"] = Get("theme", "system");
                            s["language"] = Get("language", "en");
                            s["terms"] = Get("terms", "0");
                            s["ip"] = Get("ip", "");
                            s["port"] = Get("port", "47890");
                            s["token"] = Get("token", "");
                            Dictionary<string, object> resp = new Dictionary<string, object>();
                            resp["action"] = "init";
                            resp["settings"] = s;
                            Reply(msg, resp);
                            break;
                        }
                    case "save":
                        {
                            string theme = Str(msg, "theme");
                            string lang = Str(msg, "language");
                            string terms = Str(msg, "terms");
                            string ip = Str(msg, "ip");
                            string port = Str(msg, "port");
                            string token = Str(msg, "token");
                            if (theme.Length > 0) settings["theme"] = theme;
                            if (lang.Length > 0) settings["language"] = lang;
                            if (terms.Length > 0) settings["terms"] = terms;
                            if (ip.Length > 0) settings["ip"] = ip;
                            if (port.Length > 0) settings["port"] = port;
                            if (token.Length > 0) settings["token"] = token;
                            SaveSettings();
                            Dictionary<string, object> resp = new Dictionary<string, object>();
                            resp["action"] = "saved";
                            Reply(msg, resp);
                            break;
                        }
                    case "open_url":
                        {
                            string url = Str(msg, "url");
                            if (url.StartsWith("http://") || url.StartsWith("https://"))
                            {
                                Process.Start(new ProcessStartInfo(url) { UseShellExecute = true });
                            }
                            break;
                        }
                    case "exit":
                        BeginInvoke(new Action(() => Application.Exit()));
                        break;
                    case "discover":
                        {
                            List<Dictionary<string, object>> items = Discover();
                            Dictionary<string, object> resp = new Dictionary<string, object>();
                            resp["action"] = "devices";
                            resp["items"] = items;
                            Reply(msg, resp);
                            break;
                        }
                    case "connect":
                        Connect(msg);
                        break;
                    case "disconnect":
                        Disconnect();
                        {
                            Dictionary<string, object> resp = new Dictionary<string, object>();
                            resp["action"] = "disconnected";
                            Reply(msg, resp);
                        }
                        break;
                    case "exec":
                        Exec(msg);
                        break;
                    case "adb_status":
                        AdbStatus(msg);
                        break;
                    case "adb_download":
                        AdbDownload(msg);
                        break;
                    case "adb_exec":
                        AdbExec(msg);
                        break;
                    case "adb_tcpip":
                        AdbTcpip(msg);
                        break;
                    default:
                        break;
                }
            }
            catch (Exception ex)
            {
                Dictionary<string, object> resp = new Dictionary<string, object>();
                resp["action"] = "error";
                resp["message"] = ex.Message;
                Reply(msg, resp);
            }
        }

        private static string Str(Dictionary<string, object> msg, string key)
        {
            object v;
            return msg != null && msg.TryGetValue(key, out v) && v != null ? Convert.ToString(v) : "";
        }

        private static int IntVal(Dictionary<string, object> msg, string key, int def)
        {
            object v;
            if (msg != null && msg.TryGetValue(key, out v) && v != null)
            {
                try { return Convert.ToInt32(v); } catch { }
            }
            return def;
        }

        private List<Dictionary<string, object>> Discover()
        {
            Dictionary<string, Dictionary<string, object>> results = new Dictionary<string, Dictionary<string, object>>();
            HashSet<string> targets = new HashSet<string>();

            try
            {
                foreach (NetworkInterface ni in NetworkInterface.GetAllNetworkInterfaces())
                {
                    if (ni.OperationalStatus != OperationalStatus.Up) continue;
                    if (ni.NetworkInterfaceType == NetworkInterfaceType.Loopback) continue;
                    foreach (UnicastIPAddressInformation ua in ni.GetIPProperties().UnicastAddresses)
                    {
                        if (ua.Address.AddressFamily != AddressFamily.InterNetwork) continue;
                        byte[] addr = ua.Address.GetAddressBytes();
                        byte[] mask = ua.IPv4Mask.GetAddressBytes();
                        if (mask == null) continue;
                        byte[] bc = new byte[4];
                        for (int i = 0; i < 4; i++) bc[i] = (byte)(addr[i] | (byte)~mask[i]);
                        targets.Add(new IPAddress(bc).ToString());
                        for (int host = 1; host <= 254; host++)
                        {
                            targets.Add(new IPAddress(new byte[] { addr[0], addr[1], addr[2], (byte)host }).ToString());
                        }
                    }
                }
            }
            catch { }
            targets.Add("255.255.255.255");

            using (UdpClient udp = new UdpClient())
            {
                udp.EnableBroadcast = true;
                byte[] req = Encoding.UTF8.GetBytes("VOLTKIT_DISCOVER");
                foreach (string t in targets)
                {
                    try
                    {
                        IPAddress ipa;
                        if (IPAddress.TryParse(t, out ipa))
                        {
                            udp.Send(req, req.Length, new IPEndPoint(ipa, UdpPort));
                        }
                    }
                    catch { }
                }

                DateTime deadline = DateTime.UtcNow.AddMilliseconds(2000);
                while (DateTime.UtcNow < deadline)
                {
                    int remaining = (int)(deadline - DateTime.UtcNow).TotalMilliseconds;
                    if (remaining <= 0) break;
                    try
                    {
                        udp.Client.ReceiveTimeout = Math.Max(50, Math.Min(remaining, 250));
                        IPEndPoint ep = new IPEndPoint(IPAddress.Any, 0);
                        byte[] data = udp.Receive(ref ep);
                        string text = Encoding.UTF8.GetString(data);
                        Dictionary<string, object> info;
                        try { info = ser.Deserialize<Dictionary<string, object>>(text); }
                        catch { continue; }
                        if (info == null || !info.ContainsKey("port")) continue;
                        string ip = ep.Address.ToString();
                        if (results.ContainsKey(ip)) continue;
                        Dictionary<string, object> item = new Dictionary<string, object>();
                        item["ip"] = ip;
                        item["model"] = info.ContainsKey("model") ? info["model"] : "Android";
                        item["port"] = info["port"];
                        item["version"] = info.ContainsKey("version") ? info["version"] : "";
                        results[ip] = item;
                    }
                    catch (SocketException) { }
                }
            }

            return results.Values.ToList();
        }

        private void Connect(Dictionary<string, object> msg)
        {
            string ip = Str(msg, "ip").Trim();
            int port = IntVal(msg, "port", TcpPort);
            string token = Str(msg, "token").Trim();

            Disconnect();

            Dictionary<string, object> resp = new Dictionary<string, object>();
            resp["action"] = "connected";
            try
            {
                TcpClient tcp = new TcpClient();
                Task task = tcp.ConnectAsync(ip, port);
                if (!task.Wait(4000))
                {
                    resp["ok"] = false;
                    resp["error"] = "timeout";
                    Reply(msg, resp);
                    return;
                }
                tcp.ReceiveTimeout = 35000;
                NetworkStream stream = tcp.GetStream();
                StreamWriter wr = new StreamWriter(stream, new UTF8Encoding(false));
                wr.AutoFlush = true;
                StreamReader rd = new StreamReader(stream, Encoding.UTF8);

                Dictionary<string, object> hello = new Dictionary<string, object>();
                hello["cmd"] = "hello";
                hello["token"] = token;
                wr.WriteLine(ser.Serialize(hello));
                string line = rd.ReadLine();
                if (line == null)
                {
                    tcp.Close();
                    resp["ok"] = false;
                    resp["error"] = "no answer";
                    Reply(msg, resp);
                    return;
                }
                Dictionary<string, object> answer = ser.Deserialize<Dictionary<string, object>>(line);
                bool ok = answer != null && answer.ContainsKey("ok") && Convert.ToBoolean(answer["ok"]);
                if (!ok)
                {
                    tcp.Close();
                    resp["ok"] = false;
                    resp["error"] = answer != null && answer.ContainsKey("error") ? Convert.ToString(answer["error"]) : "denied";
                    Reply(msg, resp);
                    return;
                }
                client = tcp;
                reader = rd;
                writer = wr;
                resp["ok"] = true;
                resp["model"] = answer.ContainsKey("model") ? answer["model"] : "Android";
                resp["version"] = answer.ContainsKey("version") ? answer["version"] : "";
                resp["ip"] = ip;
                Reply(msg, resp);
            }
            catch (Exception ex)
            {
                resp["ok"] = false;
                resp["error"] = ex.Message;
                Reply(msg, resp);
            }
        }

        private void Disconnect()
        {
            lock (netLock)
            {
                try { if (client != null) client.Close(); } catch { }
                client = null;
                reader = null;
                writer = null;
            }
        }

        private void Exec(Dictionary<string, object> msg)
        {
            string command = Str(msg, "command");
            Dictionary<string, object> resp = new Dictionary<string, object>();
            resp["action"] = "exec";
            resp["ok"] = false;
            resp["output"] = "";

            lock (netLock)
            {
                if (client == null || writer == null || reader == null)
                {
                    resp["error"] = "not connected";
                    Reply(msg, resp);
                    return;
                }
                try
                {
                    Dictionary<string, object> req = new Dictionary<string, object>();
                    req["cmd"] = "exec";
                    req["command"] = command;
                    writer.WriteLine(ser.Serialize(req));
                    string line = reader.ReadLine();
                    if (line == null)
                    {
                        try { client.Close(); } catch { }
                        client = null;
                        reader = null;
                        writer = null;
                        resp["error"] = "connection closed";
                    }
                    else
                    {
                        Dictionary<string, object> answer = ser.Deserialize<Dictionary<string, object>>(line);
                        bool ok = answer != null && answer.ContainsKey("ok") && Convert.ToBoolean(answer["ok"]);
                        resp["ok"] = ok;
                        resp["output"] = answer != null && answer.ContainsKey("output") ? Convert.ToString(answer["output"]) : "";
                        if (!ok && answer != null && answer.ContainsKey("error"))
                        {
                            resp["error"] = Convert.ToString(answer["error"]);
                        }
                    }
                }
                catch (Exception ex)
                {
                    resp["error"] = ex.Message;
                }
            }
            Reply(msg, resp);
        }

        private string AdbDir
        {
            get
            {
                return Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "VoltKitPC");
            }
        }

        private string AdbExe
        {
            get { return Path.Combine(AdbDir, "platform-tools", "adb.exe"); }
        }

        private string RunProcess(string exe, string args, int timeoutMs)
        {
            ProcessStartInfo psi = new ProcessStartInfo(exe, args);
            psi.UseShellExecute = false;
            psi.RedirectStandardOutput = true;
            psi.RedirectStandardError = true;
            psi.CreateNoWindow = true;
            Process p = Process.Start(psi);
            string outp = p.StandardOutput.ReadToEnd();
            string err = p.StandardError.ReadToEnd();
            if (!p.WaitForExit(timeoutMs))
            {
                try { p.Kill(); } catch { }
            }
            return (outp + err).Trim();
        }

        private void AdbStatus(Dictionary<string, object> msg)
        {
            Dictionary<string, object> resp = new Dictionary<string, object>();
            resp["action"] = "adb_status";
            bool installed = File.Exists(AdbExe);
            resp["installed"] = installed;
            resp["path"] = AdbExe;
            resp["output"] = installed ? RunProcess(AdbExe, "devices -l", 15000) : "";
            Reply(msg, resp);
        }

        private void AdbDownload(Dictionary<string, object> msg)
        {
            Dictionary<string, object> resp = new Dictionary<string, object>();
            resp["action"] = "adb_download";
            try
            {
                Directory.CreateDirectory(AdbDir);
                BroadcastMessage("adb_progress", "downloading");
                string zip = Path.Combine(AdbDir, "platform-tools.zip");
                using (WebClient wc = new WebClient())
                {
                    wc.DownloadFile(AdbZipUrl, zip);
                }
                BroadcastMessage("adb_progress", "extracting");
                string ptDir = Path.Combine(AdbDir, "platform-tools");
                if (Directory.Exists(ptDir)) Directory.Delete(ptDir, true);
                ZipFile.ExtractToDirectory(zip, AdbDir);
                try { File.Delete(zip); } catch { }
                resp["ok"] = File.Exists(AdbExe);
                resp["path"] = AdbExe;
            }
            catch (Exception ex)
            {
                resp["ok"] = false;
                resp["error"] = ex.Message;
            }
            Reply(msg, resp);
        }

        private void AdbExec(Dictionary<string, object> msg)
        {
            Dictionary<string, object> resp = new Dictionary<string, object>();
            resp["action"] = "adb_exec";
            if (!File.Exists(AdbExe))
            {
                resp["ok"] = false;
                resp["output"] = "";
                resp["error"] = "adb not installed";
                Reply(msg, resp);
                return;
            }
            string serial = Str(msg, "serial");
            string command = Str(msg, "command");
            string args = (serial.Length > 0 ? "-s " + serial + " " : "") + "shell " + command;
            resp["ok"] = true;
            resp["output"] = RunProcess(AdbExe, args, 30000);
            Reply(msg, resp);
        }

        private void AdbTcpip(Dictionary<string, object> msg)
        {
            Dictionary<string, object> resp = new Dictionary<string, object>();
            resp["action"] = "adb_exec";
            if (!File.Exists(AdbExe))
            {
                resp["ok"] = false;
                resp["output"] = "";
                resp["error"] = "adb not installed";
                Reply(msg, resp);
                return;
            }
            string serial = Str(msg, "serial");
            string args = (serial.Length > 0 ? "-s " + serial + " " : "") + "tcpip 5555";
            resp["ok"] = true;
            resp["output"] = RunProcess(AdbExe, args, 15000);
            Reply(msg, resp);
        }

        private string Get(string key, string def)
        {
            string v;
            return settings.TryGetValue(key, out v) ? v : def;
        }

        private void LoadSettings()
        {
            try
            {
                if (File.Exists(settingsPath))
                {
                    foreach (string line in File.ReadAllLines(settingsPath))
                    {
                        int idx = line.IndexOf('=');
                        if (idx > 0) settings[line.Substring(0, idx)] = line.Substring(idx + 1);
                    }
                }
            }
            catch { }
        }

        private void SaveSettings()
        {
            try
            {
                File.WriteAllLines(settingsPath, settings.Select(kv => kv.Key + "=" + kv.Value).ToArray());
            }
            catch { }
        }
    }

    static class Program
    {
        [STAThread]
        static void Main()
        {
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new MainForm());
        }
    }
}
