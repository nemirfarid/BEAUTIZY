@echo off
cd /d "%~dp0"
title BEAUTIZY - serveur de test (laisser ouvert)
echo.
echo  BEAUTIZY - serveur de test
echo  --------------------------
echo.
echo  Adresse a taper dans l'appli BEAUTIZY (Profil, tout en bas, "Serveur de test") :
for /f "tokens=2 delims=:" %%a in ('ipconfig ^| findstr /c:"IPv4"') do echo        %%a:8090
echo.
echo  Le telephone doit etre sur le meme Wi-Fi que cet ordinateur.
echo  Si Windows demande l'autorisation du pare-feu : cochez "Reseaux prives",
echo  puis cliquez sur "Autoriser l'acces".
echo.
echo  Pour valider les demandes : la page d'administration s'ouvre dans le navigateur
echo  (http://127.0.0.1:8090/_/), collection proApplications.
echo.
echo  LAISSEZ CETTE FENETRE OUVERTE. La fermer arrete le serveur.
echo.
start "" "http://127.0.0.1:8090/_/"
pocketbase.exe serve --http=0.0.0.0:8090 --dir=donnees --migrationsDir=pb_migrations --hooksDir=pb_hooks --publicDir=pb_public
echo.
echo  Le serveur s'est arrete. Si un message d'erreur apparait au-dessus, envoyez-en une photo.
pause
