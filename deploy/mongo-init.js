const appDatabase = db.getSiblingDB("instrument_guide");

appDatabase.createUser({
  user: process.env.MONGODB_APP_USERNAME,
  pwd: process.env.MONGODB_APP_PASSWORD,
  roles: [{ role: "readWrite", db: "instrument_guide" }],
});
