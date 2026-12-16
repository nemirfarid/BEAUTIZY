@echo off
cd /d "%~dp0"
title BEAUTIZY - creation du compte administrateur
echo.
echo  BEAUTIZY - serveur de test : creation de votre compte administrateur
echo  ------------------------------------------------------------------
echo.
echo  Une page va s'ouvrir dans votre navigateur.
echo  Choisissez votre e-mail et un mot de passe d'administrateur, puis validez.
echo  Ce compte sert seulement a gerer le serveur sur cet ordinateur.
echo.
echo  Quand c'est fait, FERMEZ CETTE FENETRE, puis lancez 2-Demarrer-le-serveur.bat
echo.
echo  Si aucune page ne s'ouvre : copiez dans le navigateur le lien qui commence
echo  par http://127.0.0.1:8090/_/#/pbinstall/ affiche plus bas.
echo.
pocketbase.exe serve --http=127.0.0.1:8090 --dir=donnees --migrationsDir=pb_migrations --hooksDir=pb_hooks
echo.
echo  Le serveur s'est arrete. Si un message d'erreur apparait au-dessus, envoyez-en une photo.
pause
