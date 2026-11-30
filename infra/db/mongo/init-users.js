// =============================================================================
// FleetPulse - usuario de aplicacion para MongoDB
// Se ejecuta una sola vez, despues de db/mongo/init-mongo.js.
// El usuario root solo se usa para administracion; la aplicacion usa este usuario
// con permisos readWrite sobre la base fleetpulse.
// =============================================================================

const appDb = db.getSiblingDB("fleetpulse");
const appUser = process.env.MONGO_APP_USERNAME || "fleetpulse";
const appPassword = process.env.MONGO_APP_PASSWORD;

if (!appPassword) {
  throw new Error("MONGO_APP_PASSWORD no esta definido; revisa infra/.env");
}

if (!appDb.getUser(appUser)) {
  appDb.createUser({
    user: appUser,
    pwd: appPassword,
    roles: [{ role: "readWrite", db: "fleetpulse" }]
  });
  print(`MongoDB: usuario de aplicacion '${appUser}' creado en fleetpulse`);
} else {
  print(`MongoDB: el usuario '${appUser}' ya existe; no se modifica`);
}
