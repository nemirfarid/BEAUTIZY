/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — carte de fidélité : réglages du salon et récompenses utilisées.
// Les tampons sont ajoutés dans reservations_commandes.pb.js, quand le pro marque un rendez-vous
// comme « venue effectuée » ou une commande comme remise. Détails dans fidelite.js.

onRecordCreateRequest((e) => {
  require(`${__hooks}/fidelite.js`).checkSettings(e.record);
  e.next();
}, "salons");

onRecordUpdateRequest((e) => {
  require(`${__hooks}/fidelite.js`).checkSettings(e.record);
  e.next();
}, "salons");

onRecordUpdateRequest((e) => {
  if (!e.hasSuperuserAuth()) {
    if (!e.auth) throw new UnauthorizedError("Connectez-vous.");
    require(`${__hooks}/fidelite.js`).prepareRedeem(e.record);
  }
  e.next();
}, "loyaltyCards");
