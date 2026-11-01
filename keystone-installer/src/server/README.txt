Keystone dedicated server
=========================

1. Install Java 25.
2. Run start.sh (Linux/macOS) or start.bat (Windows). The first start downloads the official
   Minecraft server from Mojang into .keystone/ and then stops, asking you to accept the EULA.
3. Open eula.txt, set eula=true (https://aka.ms/MinecraftEULA), and start again.

Put Keystone mods (.jar) in mods/. Players need Keystone with the same "both"-side mods;
the server tells them which ones are missing when they join.
