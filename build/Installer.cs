using System;
using System.Diagnostics;
using System.IO;
using System.IO.Compression;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Text;
using System.Windows.Forms;

class Installer {
    [STAThread]
    static void Main() {
        try {
            string appName = "TollTrack";
            string defaultDir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), appName);
            using (var fbd = new FolderBrowserDialog()) {
                fbd.Description = "Select install folder for TollTrack (a 'TollTrack' folder will be used).";
                fbd.SelectedPath = Path.GetDirectoryName(defaultDir);
                fbd.ShowNewFolderButton = true;
                // Simple choice dialog
            }
            // Use a simple form
            Application.EnableVisualStyles();
            var form = new Form();
            form.Text = "TollTrack Setup";
            form.Width = 520; form.Height = 220;
            form.StartPosition = FormStartPosition.CenterScreen;
            form.FormBorderStyle = FormBorderStyle.FixedDialog;
            form.MaximizeBox = false; form.MinimizeBox = false;
            var lbl = new Label(); lbl.Text = "Install TollTrack to:"; lbl.Left=15; lbl.Top=20; lbl.Width=470;
            var tb = new TextBox(); tb.Text = defaultDir; tb.Left=15; tb.Top=45; tb.Width=380;
            var browse = new Button(); browse.Text = "Browse..."; browse.Left=405; browse.Top=43; browse.Width=85;
            var cbDesk = new CheckBox(); cbDesk.Text = "Create desktop shortcut"; cbDesk.Left=15; cbDesk.Top=80; cbDesk.Width=250; cbDesk.Checked=true;
            var cbStart = new CheckBox(); cbStart.Text = "Create Start Menu shortcut"; cbStart.Left=15; cbStart.Top=105; cbStart.Width=250; cbStart.Checked=true;
            var install = new Button(); install.Text = "Install"; install.Left=305; install.Top=135; install.Width=85;
            var cancel = new Button(); cancel.Text = "Cancel"; cancel.Left=405; cancel.Top=135; cancel.Width=85;
            var status = new Label(); status.Text = ""; status.Left=15; status.Top=140; status.Width=280;
            browse.Click += (s,e)=>{ using(var d=new FolderBrowserDialog()){ d.SelectedPath=tb.Text; d.ShowNewFolderButton=true; if(d.ShowDialog()==DialogResult.OK) tb.Text = d.SelectedPath.EndsWith(appName, StringComparison.OrdinalIgnoreCase)? d.SelectedPath : Path.Combine(d.SelectedPath, appName); } };
            cancel.Click += (s,e)=>{ form.Close(); };
            install.Click += (s,e)=>{
                try {
                    install.Enabled=false; browse.Enabled=false; cancel.Enabled=false; status.Text="Installing..."; Application.DoEvents();
                    string target = tb.Text.Trim();
                    if (string.IsNullOrEmpty(target)) throw new Exception("Please choose an install folder.");
                    if (Directory.Exists(target)) {
                        // clean previous install (keep user data folder 'data' if any? data is stored in app working dir by default)
                        // but we will not delete whole dir blindly if it has data; instead remove known app subdirs
                    }
                    Directory.CreateDirectory(target);
                    string tempZip = Path.Combine(Path.GetTempPath(), "TollTrack_payload.zip");
                    using (Stream rs = Assembly.GetExecutingAssembly().GetManifestResourceStream("payload.zip")) {
                        if (rs == null) throw new Exception("Embedded payload not found.");
                        using (FileStream fs = new FileStream(tempZip, FileMode.Create, FileAccess.Write)) { rs.CopyTo(fs); }
                    }
                    // Extract
                    // Use powershell Expand-Archive for reliability on .NET Framework
                    status.Text="Extracting files..."; Application.DoEvents();
                    string ps = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.System), "WindowsPowerShell\\v1.0\\powershell.exe");
                    // extract to temp then move
                    string tempExtract = Path.Combine(Path.GetTempPath(), "TollTrack_extract_" + Guid.NewGuid().ToString("N"));
                    Directory.CreateDirectory(tempExtract);
                    var psi = new ProcessStartInfo(ps, "-NoProfile -ExecutionPolicy Bypass -Command \"Expand-Archive -LiteralPath '" + tempZip.Replace("'","''") + "' -DestinationPath '" + tempExtract.Replace("'","''") + "' -Force\"");
                    psi.UseShellExecute=false; psi.CreateNoWindow=true;
                    var p = Process.Start(psi); p.WaitForExit();
                    if (p.ExitCode != 0) throw new Exception("Extraction failed (exit " + p.ExitCode + ").");
                    // The zip contains TollTrack/* (app-image). Copy contents into target.
                    string srcRoot = Path.Combine(tempExtract, appName);
                    if (!Directory.Exists(srcRoot)) srcRoot = tempExtract;
                    CopyDir(srcRoot, target);
                    try { Directory.Delete(tempExtract, true); } catch {}
                    try { File.Delete(tempZip); } catch {}

                    string exePath = Path.Combine(target, appName + ".exe");
                    if (!File.Exists(exePath)) {
                        // search
                        string[] found = Directory.GetFiles(target, appName + ".exe", SearchOption.AllDirectories);
                        if (found.Length > 0) exePath = found[0];
                    }
                    if (cbStart.Checked) {
                        string startMenu = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.StartMenu), "Programs");
                        Directory.CreateDirectory(startMenu);
                        CreateShortcut(Path.Combine(startMenu, appName + ".lnk"), exePath, target, "TollTrack toll management application");
                    }
                    if (cbDesk.Checked) {
                        string desk = Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory);
                        CreateShortcut(Path.Combine(desk, appName + ".lnk"), exePath, target, "TollTrack toll management application");
                    }
                    // write uninstaller script
                    string uninst = Path.Combine(target, "uninstall.cmd");
                    File.WriteAllText(uninst, "@echo off\r\necho Uninstalling TollTrack...\r\n" +
                        "set /p c=This will remove " + target + " (except data folder). Continue? [y/N]: \r\n" +
                        "if /I not \"%c%\"==\"y\" exit /b\r\n" +
                        "del \"%USERPROFILE%\\Desktop\\TollTrack.lnk\" 2>nul\r\n" +
                        "del \"%APPDATA%\\Microsoft\\Windows\\Start Menu\\Programs\\TollTrack.lnk\" 2>nul\r\n" +
                        "for %%D in (app runtime) do if exist \"" + target + "\\%%D\" rmdir /s /q \"" + target + "\\%%D\"\r\n" +
                        "del \"" + target + "\\TollTrack.exe\" 2>nul\r\n" +
                        "del \"" + target + "\\*.ico\" 2>nul\r\n" +
                        "echo Done. Data files (if any) were kept in the data folder.\r\npause\r\n");
                    status.Text="Done.";
                    var res = MessageBox.Show("TollTrack was installed to:\n" + target + "\n\nLaunch TollTrack now?", "TollTrack Setup", MessageBoxButtons.YesNo, MessageBoxIcon.Information);
                    if (res == DialogResult.Yes && File.Exists(exePath)) {
                        Process.Start(new ProcessStartInfo(exePath){ WorkingDirectory = target, UseShellExecute = true });
                    }
                    form.Close();
                } catch (Exception ex) {
                    MessageBox.Show("Install failed:\n" + ex.Message, "TollTrack Setup", MessageBoxButtons.OK, MessageBoxIcon.Error);
                    install.Enabled=true; browse.Enabled=true; cancel.Enabled=true; status.Text="";
                }
            };
            form.Controls.AddRange(new Control[]{lbl,tb,browse,cbDesk,cbStart,install,cancel,status});
            form.AcceptButton = install; form.CancelButton = cancel;
            Application.Run(form);
        } catch (Exception ex) {
            MessageBox.Show("Installer error:\n" + ex.ToString(), "TollTrack Setup", MessageBoxButtons.OK, MessageBoxIcon.Error);
        }
    }

    static void CopyDir(string src, string dst) {
        Directory.CreateDirectory(dst);
        foreach (string f in Directory.GetFiles(src)) {
            string dest = Path.Combine(dst, Path.GetFileName(f));
            File.Copy(f, dest, true);
        }
        foreach (string d in Directory.GetDirectories(src)) {
            CopyDir(d, Path.Combine(dst, Path.GetFileName(d)));
        }
    }

    static void CreateShortcut(string lnkPath, string targetPath, string workDir, string desc) {
        // Use WScript.Shell via COM late binding
        Type t = Type.GetTypeFromProgID("WScript.Shell");
        object shell = Activator.CreateInstance(t);
        object shortcut = t.InvokeMember("CreateShortcut", System.Reflection.BindingFlags.InvokeMethod, null, shell, new object[]{lnkPath});
        Type st = shortcut.GetType();
        st.InvokeMember("TargetPath", System.Reflection.BindingFlags.SetProperty, null, shortcut, new object[]{targetPath});
        st.InvokeMember("WorkingDirectory", System.Reflection.BindingFlags.SetProperty, null, shortcut, new object[]{workDir});
        st.InvokeMember("Description", System.Reflection.BindingFlags.SetProperty, null, shortcut, new object[]{desc});
        st.InvokeMember("IconLocation", System.Reflection.BindingFlags.SetProperty, null, shortcut, new object[]{targetPath + ",0"});
        st.InvokeMember("Save", System.Reflection.BindingFlags.InvokeMethod, null, shortcut, null);
    }
}
