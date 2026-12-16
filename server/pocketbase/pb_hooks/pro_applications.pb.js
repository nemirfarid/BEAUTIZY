/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — date de décision des demandes pro, mise par le serveur lui-même.
// Quand l'administrateur passe une demande en « APPROVED » ou « REJECTED » dans le tableau de bord,
// la date est remplie. Quand le demandeur renvoie une demande refusée, elle est effacée.
onRecordUpdate((e) => {
  const status = e.record.get("status");
  if (status === "APPROVED" || status === "REJECTED") {
    if (e.record.getDateTime("decidedAt").isZero()) e.record.set("decidedAt", new DateTime());
  } else {
    e.record.set("decidedAt", "");
  }
  e.next();
}, "proApplications");
