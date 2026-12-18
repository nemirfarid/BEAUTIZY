@echo off
cd /d "%~dp0"
title BEAUTIZY - essai de restauration d'une sauvegarde
echo.
echo  BEAUTIZY - essai de restauration d'une sauvegarde
echo  -------------------------------------------------
echo.
echo  Ce test ne touche pas a vos vraies donnees : la sauvegarde est ouverte
echo  dans un dossier a part (essai-restauration) et sur une autre adresse
echo  (http://127.0.0.1:8091/_/). Le vrai serveur peut rester ouvert.
echo.
set "ZIP=%~1"
if "%ZIP%"=="" (
  for /f "delims=" %%f in ('dir /b /o-d "donnees\backups\*.zip" 2^>nul') do (
    set "ZIP=donnees\backups\%%f"
    goto trouve
  )
)
:trouve
if "%ZIP%"=="" (
  echo  Aucune sauvegarde trouvee dans donnees\backups.
  echo  La premiere est faite cette nuit a 3 h si le serveur est ouvert,
  echo  ou tout de suite dans la page d'administration : Settings, Backups,
  echo  bouton "Initialize new backup".
  echo.
  pause
  exit /b 1
)
echo  Sauvegarde essayee : %ZIP%
echo.
if exist "essai-restauration" rmdir /s /q "essai-restauration"
mkdir "essai-restauration"
tar -xf "%ZIP%" -C "essai-restauration"
if errorlevel 1 (
  echo  La sauvegarde n'a pas pu etre ouverte. Elle est peut-etre abimee :
  echo  essayez la precedente en la glissant sur ce fichier .bat.
  pause
  exit /b 1
)
echo  Sauvegarde ouverte. La page d'administration de l'ESSAI va s'ouvrir.
echo  Connectez-vous avec le compte administrateur de la date de la sauvegarde,
echo  puis verifiez que vos demandes, salons et etablissements sont bien la.
echo.
echo  Quand vous avez fini, FERMEZ CETTE FENETRE. Le dossier essai-restauration
echo  peut ensuite etre supprime.
echo.
start "" "http://127.0.0.1:8091/_/"
pocketbase.exe serve --http=127.0.0.1:8091 --dir=essai-restauration --migrationsDir=pb_migrations --hooksDir=pb_hooks
pause
