@echo off
cd /d "%~dp0"
title BEAUTIZY - installation du plan de l'Algerie
echo.
echo  BEAUTIZY - installation du plan de l'Algerie (OpenStreetMap)
echo  --------------------------------------------------------
echo.
echo  Avant : fermez la fenetre noire du serveur (2-Demarrer-le-serveur.bat).
echo  Le plan est telecharge une seule fois et reste sur cet ordinateur.
echo  Comptez plusieurs centaines de Mo : laissez cette fenetre ouverte jusqu'a la fin.
echo.
if not exist pmtiles.exe (
  echo  pmtiles.exe manque dans ce dossier. Recopiez le dossier du serveur de test en entier.
  echo.
  pause
  exit /b
)
if exist plan-source.txt del plan-source.txt
pocketbase.exe plan-algerie --dir=donnees --migrationsDir=pb_migrations --hooksDir=pb_hooks
if not exist plan-source.txt (
  echo.
  pause
  exit /b
)
set /p SOURCE=<plan-source.txt
if not exist pb_public\carte mkdir pb_public\carte
if exist pb_public\carte\algerie-nouveau.pmtiles del pb_public\carte\algerie-nouveau.pmtiles
echo.
echo  Telechargement de l'Algerie seulement (le reste du monde n'est pas copie)...
echo.
pmtiles.exe extract "%SOURCE%" pb_public\carte\algerie-nouveau.pmtiles --bbox=-8.7,18.9,12.0,37.2 --maxzoom=15
if errorlevel 1 goto echec
if not exist pb_public\carte\algerie-nouveau.pmtiles goto echec
if exist pb_public\carte\algerie.pmtiles del pb_public\carte\algerie.pmtiles
move /y pb_public\carte\algerie-nouveau.pmtiles pb_public\carte\algerie.pmtiles >nul
del plan-source.txt
echo.
echo  Plan de l'Algerie installe.
echo  Relancez 2-Demarrer-le-serveur.bat, puis ouvrez "Carte des salons" dans l'appli.
echo.
pause
exit /b
:echec
echo.
echo  Le telechargement n'a pas abouti. Verifiez la connexion Internet et relancez ce fichier.
echo  L'ancien plan, s'il y en avait un, est conserve.
if exist pb_public\carte\algerie-nouveau.pmtiles del pb_public\carte\algerie-nouveau.pmtiles
echo.
pause
