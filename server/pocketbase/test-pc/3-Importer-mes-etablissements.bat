@echo off
cd /d "%~dp0"
title BEAUTIZY - import des etablissements
echo.
echo  BEAUTIZY - import de votre liste d'etablissements pour la carte
echo  ---------------------------------------------------------------
echo.
echo  Avant : fermez la fenetre noire du serveur (2-Demarrer-le-serveur.bat).
echo.
set "FICHIER=%~1"
if "%FICHIER%"=="" set "FICHIER=etablissements.csv"
if not exist "%FICHIER%" (
  echo  Fichier introuvable : %FICHIER%
  echo.
  echo  Glissez votre fichier CSV sur ce fichier .bat,
  echo  ou nommez-le etablissements.csv et placez-le dans ce dossier.
  echo.
  pause
  exit /b
)
echo  Fichier : %FICHIER%
echo.
pocketbase.exe importer-etablissements "%FICHIER%" --dir=donnees --migrationsDir=pb_migrations --hooksDir=pb_hooks
echo.
echo  Relancez ensuite 2-Demarrer-le-serveur.bat, puis ouvrez la carte dans l'appli.
echo.
pause
