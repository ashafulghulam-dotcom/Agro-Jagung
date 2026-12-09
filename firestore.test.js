const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "farmer_alice_01";
const BOB_UID = "farmer_bob_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

// --- 1. UNAUTHENTICATED & DEFAULT DENY ---

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plots").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("harvests").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("other_collection").doc("doc1").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_1").set({
      name: "Blok A",
      variety: "NK 212",
      areaHectares: 1.5,
      growthStage: "VEGETATIF",
      daysAfterPlanting: 30,
      estimatedYieldKg: 9000,
      locationName: "Grobogan",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// --- 2. CORN PLOTS (HULU) ---

test("Corn plots: owner CRUD, partial stage update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Empty subcollection list succeeds for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("plots").get());
  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("plots").get());

  // Valid Kotlin-mirrored create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_north").set({
      name: "Blok Utara A1",
      variety: "NK 212",
      areaHectares: 2.0,
      growthStage: "VEGETATIF",
      daysAfterPlanting: 28,
      estimatedYieldKg: 14000,
      locationName: "Purwodadi, Grobogan",
      notes: "Pupuk dasar selesai",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial stage update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_north").update({
      growthStage: "BERBUNGA",
      daysAfterPlanting: 50,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / @DocumentId `id` injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_bad").set({
      id: "plot_bad",
      name: "Bad",
      variety: "Bisi 18",
      areaHectares: 1.0,
      growthStage: "TANAM",
      daysAfterPlanting: 5,
      estimatedYieldKg: 7000,
      locationName: "Tuban",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_north").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_future").set({
      name: "Blok Masa Depan",
      variety: "P32",
      areaHectares: 1.0,
      growthStage: "TANAM",
      daysAfterPlanting: 1,
      estimatedYieldKg: 7000,
      locationName: "Kediri",
      notes: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user get/update/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_north").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_north").delete());
});

// --- 3. HARVEST RECORDS & TERMINAL STATE LOCK ---

test("Harvests: valid create, status progression, and TERJUAL terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("harvests").doc("harv_01").set({
      plotName: "Blok Utara A1",
      variety: "NK 212",
      weightKg: 4200.5,
      moisturePercent: 18.5,
      qualityGrade: "GRADE_A",
      pricePerKg: 5600,
      totalRevenue: 23522800,
      buyerName: "UD Sumber Tani",
      status: "DIJEMUR",
      harvestDateMillis: Date.now() - 3600000,
      notes: "Jemur hari pertama",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update to TERJUAL succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("harvests").doc("harv_01").update({
      status: "TERJUAL",
      buyerName: "UD Sumber Tani",
      pricePerKg: 5800,
      totalRevenue: 24362900,
      updatedAt: pastDate(1000),
    })
  );

  // Subsequent update after TERJUAL must be blocked by terminal state lock
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("harvests").doc("harv_01").update({
      pricePerKg: 6000,
      totalRevenue: 25203000,
      updatedAt: pastDate(500),
    })
  );

  // Out-of-bounds moisture rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("harvests").doc("harv_bad").set({
      plotName: "Blok B",
      variety: "Bisi 18",
      weightKg: 1000,
      moisturePercent: 90,
      qualityGrade: "GRADE_A",
      pricePerKg: 5500,
      totalRevenue: 5500000,
      buyerName: "",
      status: "TERCATAT",
      harvestDateMillis: Date.now(),
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

// --- 4. COLLECTORS & MARKET PRICES ---

test("Collectors & Market Prices: periodic sync and trend logging", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collectors").doc("col_01").set({
      name: "UD Sumber Tani",
      marketLocation: "Pasar Induk Purwodadi",
      phone: "081234567890",
      offeredPricePerKg: 5750,
      pickupSchedule: "Setiap Senin & Kamis",
      minQuotaKg: 1000,
      lastSyncMillis: Date.now() - 1000,
      status: "AKTIF",
      notes: "KA maksimal 15%",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Periodic sync partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("collectors").doc("col_01").update({
      offeredPricePerKg: 5850,
      pickupSchedule: "Setiap Selasa & Jumat",
      lastSyncMillis: Date.now(),
      status: "TERJADWAL",
      updatedAt: pastDate(1000),
    })
  );

  // Market price log
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("market_prices").doc("mp_01").set({
      dateLabel: "09 Des",
      recordedAtMillis: Date.now(),
      dryKernelPrice: 5850,
      wetKernelPrice: 4500,
      marketSource: "UD Sumber Tani",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("collectors").doc("col_01").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("market_prices").doc("mp_01").get());
});

// --- 5. MONTHLY FINANCE, INVENTORY & SMART ALERTS ---

test("Finance, Inventory, and Smart Alerts: schema bounds and partial mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);

  // Valid transaction
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_01").set({
      title: "Pembelian Pupuk Urea 4 sak",
      type: "PENGELUARAN",
      category: "PUPUK",
      amount: 460000,
      monthKey: "2026-12",
      transactionDateMillis: Date.now(),
      notes: "Kios Tani Makmur",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid monthKey rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      title: "Invalid month",
      type: "PENGELUARAN",
      category: "PUPUK",
      amount: 100000,
      monthKey: "Des-2026",
      transactionDateMillis: Date.now(),
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid fertilizer inventory & quick stock adjust
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_urea").set({
      name: "Pupuk Urea Bersubsidi",
      category: "PUPUK",
      quantity: 150,
      unit: "kg",
      minStockThreshold: 50,
      unitPrice: 2300,
      notes: "Stok musim tanam 1",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_urea").update({
      quantity: 145,
      updatedAt: pastDate(1000),
    })
  );

  // Negative stock rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("inv_urea").update({
      quantity: -5,
      updatedAt: pastDate(500),
    })
  );

  // Smart alert create & acknowledge
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_01").set({
      title: "Jadwal Pupuk Susulan",
      message: "Aplikasikan Urea pada Blok Utara pada 25 HST",
      category: "PUPUK",
      priority: "TINGGI",
      acknowledged: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_01").update({
      acknowledged: true,
      updatedAt: pastDate(1000),
    })
  );

  // Ghost field on update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_01").update({
      acknowledged: false,
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

// --- 6. PLANTING CALENDAR CHECKLIST & PER-PLOT PROFITABILITY LINKING ---

test("Plots completedTasks checklist & Transactions optional plotName edit parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_cal").set({
      name: "Blok Timur B2",
      variety: "P32",
      areaHectares: 1.5,
      growthStage: "TANAM",
      daysAfterPlanting: 10,
      estimatedYieldKg: 11250,
      locationName: "Lamongan",
      notes: "",
      completedTasks: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update completedTasks checklist only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_cal").update({
      completedTasks: ["pra_tanam", "pupuk_dasar"],
      updatedAt: pastDate(1000),
    })
  );

  // Full transaction with optional plotName and full edit
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_plot").set({
      title: "Pupuk NPK Blok Timur",
      type: "PENGELUARAN",
      category: "PUPUK",
      amount: 550000,
      monthKey: "2026-12",
      transactionDateMillis: Date.now() - 86400000,
      plotName: "Blok Timur B2",
      notes: "Tahap 1",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_plot").update({
      title: "Pupuk NPK Blok Timur (Revisi)",
      type: "PENGELUARAN",
      category: "PUPUK",
      amount: 600000,
      monthKey: "2026-12",
      transactionDateMillis: Date.now() - 86400000,
      plotName: "Blok Timur B2",
      notes: "Revisi nota kios",
      updatedAt: pastDate(1000),
    })
  );
});

