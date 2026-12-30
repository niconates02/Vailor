VAILOR SERVER, {version}  (Minecraft {minecraft}, Fabric Loader {loader})

ON A WINDOWS PC
1. Right-click the zip file and choose Extract All. Put the folder where it can stay, for example C:\Vailor-Server.
2. Install Java 25 (free): https://adoptium.net/temurin/releases/?version=25
   Choose Windows, x64, and the .msi file.
3. Double-click "Start Server". If Windows warns about an unknown file, choose More info, then Run anyway.
4. The first time it gets the server file from Fabric, and asks whether you accept Minecraft's EULA. Read it, and type yes if you do.
5. If Windows asks about the firewall, allow private networks.
6. It is ready when a line says Done. The window shows the address for players on your home network.
7. To stop the server type stop in its window and press Enter. Do not just close the window.

The PC needs 8 GB of memory, better 16. It must stay on and awake while people play.

ON LINUX
Install Java 25, unpack the zip file, and run:  bash start-server.sh

MAKE YOURSELF OPERATOR
Type in the server window:  op YourName

FRIENDS OUTSIDE YOUR HOME
1. In your router, forward port 25565 (TCP) to this PC. Friends then join with your home's public address.
2. Let in only people you know. In the server window type:  whitelist on   and for each player:  whitelist add TheirName

RENTED SERVER INSTEAD
In the control panel choose Fabric, Minecraft {minecraft}, loader {loader} or newer. Stop the server, upload everything from the "mods"
folder here into its "mods" folder, set simulation-distance to 6, and start with a new world.

UPDATING FROM AN OLDER TEST VERSION
Your world carries over, with your elves and pets. Do this in one go:
1. Everybody leaves the game. Type stop in the server window.
2. Copy the "world" folder somewhere safe. There is no way back to the old version without that copy.
3. In the server's "mods" folder delete the files that begin with vailor- and put in those from the "mods" folder here.
4. Every player runs the new Vailor-Installer.exe. Old and new versions cannot play together.
5. Start the server again.

FOR EVERYBODY
- This is for a Fabric server. Paper, Spigot and Bukkit servers cannot load it.
- Every player needs the same version: Vailor-Installer.exe of {version}.
- Leave the game rule for mob griefing on. Without it house elves do not farm, and some animals and warning signs do nothing.
- simulation-distance is set to 6 in server.properties. In our test with five players far apart the server then needed about a third less
  time than with 10. Animals, crops and machines more than 6 chunks from every player rest until somebody comes nearer.
- This is a test version. Use a world you can afford to lose.
Not an official Minecraft product. Not associated with Mojang or Microsoft.
