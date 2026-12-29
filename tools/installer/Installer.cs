// Vailor's installer for Windows. Built by tools/installer/build.py with the C# compiler that Windows brings along
// (C# 5, .NET Framework 4.x), so players need nothing but the Minecraft launcher.
//   Vailor-Installer.exe                                    the window
//   Vailor-Installer.exe /install|/remove [/minecraft:<folder>] [/game:<folder>] [/log:<file>]    without a window, for tests
//   Vailor-Installer.exe /picture:<png>                     draws the window into a file without showing it
using System;
using System.Collections.Generic;
using System.Diagnostics;
using System.Drawing;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Reflection;
using System.Text;
using System.Threading;
using System.Web.Script.Serialization;
using System.Windows.Forms;

[assembly: AssemblyTitle("Vailor Installer")]
[assembly: AssemblyProduct("Vailor")]
[assembly: AssemblyDescription("Installs the Vailor mods for Minecraft")]

/// <summary>Something the player can put right. Its text is shown as it is.</summary>
class Trouble : Exception { public Trouble(string text) : base(text) { } }

/// <summary>What is installed where. Knows nothing about windows.</summary>
class Setup
{
    const string ProfileKey = "vailor";
    const string Listing = "vailor-installed.txt";
    static readonly UTF8Encoding Utf8 = new UTF8Encoding(false);

    readonly string minecraft;
    public readonly string Game;
    readonly bool real;

    public Setup(string minecraft, string game)
    {
        string roaming = Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData);
        real = minecraft == null;
        this.minecraft = minecraft ?? Path.Combine(roaming, ".minecraft");
        Game = game ?? Path.Combine(roaming, ".vailor");
    }

    string Mods { get { return Path.Combine(Game, "mods"); } }

    /// <summary>The launcher from the website and the one from the Microsoft Store may each keep a list of their own.</summary>
    List<string> ProfileFiles()
    {
        return new[] { "launcher_profiles.json", "launcher_profiles_microsoft_store.json" }
            .Select(name => Path.Combine(minecraft, name)).Where(File.Exists).ToList();
    }

    public bool Installed { get { return File.Exists(Path.Combine(Game, Listing)); } }

    public string InstalledVersion
    {
        get { return Installed ? File.ReadLines(Path.Combine(Game, Listing)).FirstOrDefault() ?? "" : ""; }
    }

    public static string Version { get { return Text("version.txt").Trim(); } }

    public void Install()
    {
        Check();
        List<string> old = OurMods();
        MustBeFree(old);

        // Unpacked completely before anything old goes, so a full disk leaves the old version working.
        string fresh = Path.Combine(Game, "mods-new");
        if (Directory.Exists(fresh)) Directory.Delete(fresh, true);
        Directory.CreateDirectory(fresh);
        List<string> names = new List<string>();
        using (ZipArchive zip = new ZipArchive(Resource("mods.zip"), ZipArchiveMode.Read))
        {
            foreach (ZipArchiveEntry entry in zip.Entries)
            {
                string name = Path.GetFileName(entry.FullName);
                entry.ExtractToFile(Path.Combine(fresh, name));
                names.Add(name);
            }
        }

        string id = Text("version-id.txt").Trim();
        string folder = Path.Combine(minecraft, "versions", id);
        string file = Path.Combine(folder, id + ".json");
        if (!File.Exists(file))
        {
            Directory.CreateDirectory(folder);
            File.WriteAllText(file, Text("version.json"), Utf8);
        }

        Directory.CreateDirectory(Mods);
        // Written first with old and new names: if the move is interrupted, the next run still knows what is ours.
        WriteListing(old.Select(Path.GetFileName).Union(names));
        foreach (string mod in old) File.Delete(mod);
        foreach (string name in names)
        {
            string target = Path.Combine(Mods, name);
            if (File.Exists(target)) File.Delete(target);
            File.Move(Path.Combine(fresh, name), target);
        }
        Directory.Delete(fresh, true);
        WriteListing(names);

        // Keys, language and picture settings come along the first time.
        string options = Path.Combine(minecraft, "options.txt");
        string ours = Path.Combine(Game, "options.txt");
        if (File.Exists(options) && !File.Exists(ours)) File.Copy(options, ours);

        foreach (string list in ProfileFiles()) Change(list, profiles => AddProfile(profiles, id));
    }

    /// <summary>Takes away what Install put there. Worlds, settings and mods the player added stay.</summary>
    public void Remove()
    {
        Check();
        List<string> old = OurMods();
        MustBeFree(old);
        foreach (string mod in old) File.Delete(mod);
        File.Delete(Path.Combine(Game, Listing));
        foreach (string list in ProfileFiles()) Change(list, profiles => profiles.Remove(ProfileKey));
    }

    void Check()
    {
        if (ProfileFiles().Count == 0)
            throw new Trouble("The Minecraft launcher was not found on this PC.\n\nInstall Minecraft: Java Edition, start its launcher once and sign in. Then try again.");
        // The launcher writes its list again when it closes, and would forget Vailor.
        if (real && Process.GetProcesses().Any(IsLauncher))
            throw new Trouble("The Minecraft launcher is open.\n\nClose the game and the launcher, then try again.");
    }

    static bool IsLauncher(Process process)
    {
        string name = process.ProcessName;
        if (name.Equals("MinecraftLauncher", StringComparison.OrdinalIgnoreCase)) return true;
        if (!name.Equals("Minecraft", StringComparison.OrdinalIgnoreCase)) return false;
        return true;
    }

    /// <summary>The mods of an earlier install: those on our list. Anything else in the folder belongs to the player.</summary>
    List<string> OurMods()
    {
        string listing = Path.Combine(Game, Listing);
        if (!File.Exists(listing)) return new List<string>();
        return File.ReadAllLines(listing).Skip(1).Where(line => line.Trim().Length > 0)
            .Select(line => Path.Combine(Mods, Path.GetFileName(line.Trim()))).Where(File.Exists).ToList();
    }

    static void MustBeFree(IEnumerable<string> files)
    {
        foreach (string file in files)
        {
            try { using (new FileStream(file, FileMode.Open, FileAccess.ReadWrite, FileShare.None)) { } }
            catch (IOException) { throw new Trouble("Vailor is running.\n\nClose the game, then try again."); }
        }
    }

    void WriteListing(IEnumerable<string> names)
    {
        File.WriteAllLines(Path.Combine(Game, Listing), new[] { Version }.Concat(names), Utf8);
    }

    void AddProfile(Dictionary<string, object> profiles, string id)
    {
        string now = DateTime.UtcNow.ToString("yyyy-MM-ddTHH:mm:ss.fffZ");
        object known;
        Dictionary<string, object> profile = profiles.TryGetValue(ProfileKey, out known) ? known as Dictionary<string, object> : null;
        if (profile == null)
        {
            // Only the first time, so that a player's own name, picture and memory setting survive an update.
            profile = new Dictionary<string, object>();
            profile["created"] = now;
            profile["icon"] = "data:image/png;base64," + Convert.ToBase64String(Bytes("icon.png"));
            profile["javaArgs"] = "-Xmx4G";
            profile["name"] = "Vailor";
            profile["type"] = "custom";
        }
        profile["gameDir"] = Game;
        profile["lastUsed"] = now;
        profile["lastVersionId"] = id;
        profiles[ProfileKey] = profile;
    }

    static void Change(string file, Action<Dictionary<string, object>> change)
    {
        JavaScriptSerializer json = new JavaScriptSerializer { MaxJsonLength = int.MaxValue };
        Dictionary<string, object> all;
        try { all = json.Deserialize<Dictionary<string, object>>(File.ReadAllText(file, Encoding.UTF8)); }
        catch (ArgumentException) { all = null; }
        object profiles;
        if (all == null || !all.TryGetValue("profiles", out profiles) || !(profiles is Dictionary<string, object>))
            throw new Trouble("The launcher's list of installations could not be read:\n" + file + "\n\nNothing in it was changed.");
        change((Dictionary<string, object>)profiles);
        string fresh = file + ".vailor-new";
        File.WriteAllText(fresh, json.Serialize(all), Utf8);
        // Swaps in one go and keeps the list as it was.
        File.Replace(fresh, file, file + ".before-vailor");
    }

    static Stream Resource(string name)
    {
        Stream stream = Assembly.GetExecutingAssembly().GetManifestResourceStream(name);
        if (stream == null) throw new InvalidOperationException("missing in the installer: " + name);
        return stream;
    }

    public static byte[] Bytes(string name)
    {
        using (Stream stream = Resource(name))
        using (MemoryStream copy = new MemoryStream()) { stream.CopyTo(copy); return copy.ToArray(); }
    }

    static string Text(string name) { return Encoding.UTF8.GetString(Bytes(name)); }
}

class Window : Form
{
    static readonly Color Green = Color.FromArgb(24, 74, 58), Paper = Color.FromArgb(247, 235, 205), Ink = Color.FromArgb(48, 38, 30), Brown = Color.FromArgb(120, 58, 20);
    const string Done = "Vailor is installed.\n\nOpen the Minecraft launcher, choose \"Vailor\" next to the Play button and press Play. The first start downloads a few files and takes longer.\n\nYour guide book is waiting for you in the game.";

    public bool Quiet;
    public void ShowDone() { message.Text = Done; }
    protected override bool ShowWithoutActivation { get { return Quiet; } }

    readonly Setup setup;
    readonly Label message;
    readonly Button install, remove;

    public Window(Setup setup)
    {
        this.setup = setup;
        Text = "Vailor Installer";
        SuspendLayout();
        ClientSize = new Size(540, 390);
        FormBorderStyle = FormBorderStyle.FixedSingle;
        MaximizeBox = false;
        StartPosition = FormStartPosition.CenterScreen;
        BackColor = Paper;
        ForeColor = Ink;
        Font = new Font("Segoe UI", 10f);
        Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath);

        Panel head = new Panel { BackColor = Green, Bounds = new Rectangle(0, 0, 540, 88) };
        PictureBox book = new PictureBox { Bounds = new Rectangle(20, 14, 56, 56), SizeMode = PictureBoxSizeMode.Zoom, Image = Image.FromStream(new MemoryStream(Setup.Bytes("icon.png"))) };
        Label title = new Label { Text = "Vailor", ForeColor = Paper, Font = new Font("Segoe UI Semibold", 20f), Bounds = new Rectangle(86, 8, 400, 42) };
        Label version = new Label { Text = "Version " + Setup.Version + " for Minecraft 26.4.1", ForeColor = Paper, Bounds = new Rectangle(90, 52, 430, 26) };
        head.Controls.AddRange(new Control[] { book, title, version });

        message = new Label { Bounds = new Rectangle(24, 106, 492, 186) };
        install = Pushable(new Rectangle(24, 300, 240, 42), true);
        install.Click += (sender, e) => Do(setup.Install, Done);
        remove = Pushable(new Rectangle(276, 300, 240, 42), false);
        remove.Text = "Remove";
        remove.Click += (sender, e) =>
        {
            if (MessageBox.Show(this, "Remove the Vailor mods from this PC?\n\nYour worlds stay in\n" + setup.Game, "Vailor", MessageBoxButtons.OKCancel, MessageBoxIcon.Question) == DialogResult.OK)
                Do(setup.Remove, "Vailor is removed. Your worlds are still in\n" + setup.Game);
        };
        Label small = new Label { Text = "Not an official Minecraft product. Not associated with Mojang or Microsoft.", Font = new Font("Segoe UI", 7.5f), ForeColor = Brown, Bounds = new Rectangle(24, 356, 500, 20) };
        Controls.AddRange(new Control[] { head, message, install, remove, small });
        AcceptButton = install;
        // Last, so that everything above is scaled with the screen.
        AutoScaleDimensions = new SizeF(96, 96);
        AutoScaleMode = AutoScaleMode.Dpi;
        ResumeLayout(false);
        PerformAutoScale();

        message.Text = !setup.Installed
            ? "Adds the Vailor mods to your Minecraft launcher.\n\nVailor gets a folder of its own, so your other worlds and mods stay as they are. You need Minecraft: Java Edition.\n\nClose the game and the launcher first."
            : setup.InstalledVersion == Setup.Version
                ? "This version of Vailor is already installed.\n\nInstall it again if something is broken. Your worlds stay."
                : "Version " + setup.InstalledVersion + " is installed. This updates it to version " + Setup.Version + ".\n\nYour worlds stay. To be safe, copy a world you care about before you play it with a new version.";
        ShowButtons();
    }

    static Button Pushable(Rectangle bounds, bool main)
    {
        Button button = new Button { Bounds = bounds, FlatStyle = FlatStyle.Flat, BackColor = main ? Green : Paper, ForeColor = main ? Paper : Ink, UseVisualStyleBackColor = false };
        button.FlatAppearance.BorderColor = Green;
        return button;
    }

    void ShowButtons()
    {
        install.Text = !setup.Installed ? "Install" : setup.InstalledVersion == Setup.Version ? "Install again" : "Update";
        remove.Visible = setup.Installed;
    }

    void Do(Action work, string done)
    {
        Cursor = Cursors.WaitCursor;
        install.Enabled = remove.Enabled = false;
        message.Text = "One moment...";
        message.Refresh();
        try { work(); message.Text = done; }
        catch (Trouble trouble) { message.Text = trouble.Message; }
        catch (Exception e) { message.Text = "That did not work:\n" + e.Message + "\n\nPlease send this text to whoever gave you the installer."; }
        install.Enabled = remove.Enabled = true;
        Cursor = Cursors.Default;
        ShowButtons();
    }
}

static class Program
{
    [STAThread]
    static int Main(string[] args)
    {
        Func<string, string> value = name => args.Where(a => a.StartsWith("/" + name + ":")).Select(a => a.Substring(name.Length + 2)).FirstOrDefault();
        Setup setup = new Setup(value("minecraft"), value("game"));
        if (args.Contains("/install") || args.Contains("/remove"))
        {
            string result = "ok";
            try { if (args.Contains("/install")) setup.Install(); else setup.Remove(); }
            catch (Exception e) { result = e is Trouble ? e.Message : e.ToString(); }
            if (value("log") != null) File.WriteAllText(value("log"), result);
            return result == "ok" ? 0 : 1;
        }
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        Window window = new Window(setup);
        if (value("picture") != null)
        {
            // Far off the screen: controls only draw themselves in a window that is open.
            window.Quiet = true;
            window.StartPosition = FormStartPosition.Manual;
            window.Location = new Point(-20000, -20000);
            window.ShowInTaskbar = false;
            window.Show();
            if (args.Contains("/done")) window.ShowDone();
            Application.DoEvents();
            using (Bitmap picture = new Bitmap(window.Width, window.Height))
            {
                window.DrawToBitmap(picture, new Rectangle(Point.Empty, window.Size));
                picture.Save(value("picture"));
            }
            return 0;
        }
        Application.Run(window);
        return 0;
    }
}
