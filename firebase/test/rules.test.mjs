// Checks firebase/firestore.rules in the Firestore emulator. From the repository root:
//   firebase emulators:exec --only firestore --project demo-azucarillo "npm --prefix firebase/test test"
import { after, before, beforeEach, describe, test } from "node:test";
import { readFileSync } from "node:fs";
import { assertFails, assertSucceeds, initializeTestEnvironment } from "@firebase/rules-unit-testing";
import {
  Bytes, collection, deleteDoc, doc, getDoc, getDocs, serverTimestamp, setDoc, writeBatch,
} from "firebase/firestore";

const FID = "AAAAAAAAAAAAAAAAAAAAAA"; // 22 characters, like a real family id
const SECRET = "SSSSSSSSSSSSSSSSSSSSSS";
const CHILD = "child-uid";
const PARENT = "parent-uid";
const STRANGER = "stranger-uid";

let env;

const db = (uid) => env.authenticatedContext(uid).firestore();
const sealed = () => ({
  v: 1,
  nonce: Bytes.fromUint8Array(new Uint8Array(12)),
  data: Bytes.fromUint8Array(new Uint8Array([1, 2, 3])),
  updatedAt: serverTimestamp(),
});

async function createFamily() {
  const child = db(CHILD);
  await assertSucceeds(setDoc(doc(child, `families/${FID}`), { owner: CHILD, createdAt: serverTimestamp() }));
  await assertSucceeds(setDoc(doc(child, `families/${FID}/private/join`), { secret: SECRET }));
  await assertSucceeds(setDoc(doc(child, `families/${FID}/data/state`), sealed()));
}

async function joinAsParent(name) {
  const member = { secret: SECRET, joinedAt: serverTimestamp() };
  if (name) member.name = name;
  return setDoc(doc(db(PARENT), `families/${FID}/members/${PARENT}`), member);
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-azucarillo",
    firestore: { rules: readFileSync(new URL("../firestore.rules", import.meta.url), "utf8") },
  });
});

after(async () => env.cleanup());

beforeEach(async () => env.clearFirestore());

describe("the child's phone", () => {
  test("creates a family as itself and writes its data", createFamily);

  test("can't create a family for someone else", async () => {
    await assertFails(setDoc(doc(db(CHILD), `families/${FID}`), { owner: PARENT, createdAt: serverTimestamp() }));
  });

  test("can't add other fields or odd document ids", async () => {
    await createFamily();
    await assertFails(setDoc(doc(db(CHILD), `families/${FID}/data/state`), { ...sealed(), plain: "Barriga 3" }));
    await assertFails(setDoc(doc(db(CHILD), `families/${FID}/data/notes`), sealed()));
    await assertSucceeds(setDoc(doc(db(CHILD), `families/${FID}/data/m-2026-12`), sealed()));
  });

  test("sees who follows it and deletes everything", async () => {
    await createFamily();
    await assertSucceeds(joinAsParent("Mamá"));
    const members = await assertSucceeds(getDocs(collection(db(CHILD), `families/${FID}/members`)));
    if (members.size !== 1) throw new Error(`expected 1 member, got ${members.size}`);
    const child = db(CHILD);
    const batch = writeBatch(child);
    batch.delete(doc(child, `families/${FID}/data/state`));
    batch.delete(doc(child, `families/${FID}/members/${PARENT}`));
    batch.delete(doc(child, `families/${FID}/private/join`));
    batch.delete(doc(child, `families/${FID}`));
    await assertSucceeds(batch.commit());
  });

  test("can't read the join secret back", async () => {
    await createFamily();
    await assertFails(getDoc(doc(db(CHILD), `families/${FID}/private/join`)));
  });
});

describe("a parent's phone", () => {
  test("joins with the secret and reads the data", async () => {
    await createFamily();
    await assertSucceeds(joinAsParent("Papá"));
    await assertSucceeds(getDocs(collection(db(PARENT), `families/${FID}/data`)));
    await assertSucceeds(getDoc(doc(db(PARENT), `families/${FID}`)));
  });

  test("can't join without the right secret or as someone else", async () => {
    await createFamily();
    const parent = db(PARENT);
    await assertFails(setDoc(doc(parent, `families/${FID}/members/${PARENT}`), { secret: "x".repeat(22), joinedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(parent, `families/${FID}/members/${STRANGER}`), { secret: SECRET, joinedAt: serverTimestamp() }));
    await assertFails(setDoc(doc(parent, `families/${FID}/members/${PARENT}`), { secret: SECRET, joinedAt: serverTimestamp(), role: "owner" }));
  });

  test("can't write the data or the join secret", async () => {
    await createFamily();
    await assertSucceeds(joinAsParent());
    await assertFails(setDoc(doc(db(PARENT), `families/${FID}/data/state`), sealed()));
    await assertFails(deleteDoc(doc(db(PARENT), `families/${FID}/data/state`)));
    await assertFails(getDoc(doc(db(PARENT), `families/${FID}/private/join`)));
  });

  test("sees the other linked phones but can't remove them", async () => {
    await createFamily();
    await assertSucceeds(joinAsParent("Mamá"));
    await assertSucceeds(setDoc(doc(db(STRANGER), `families/${FID}/members/${STRANGER}`), { secret: SECRET, joinedAt: serverTimestamp() }));
    const members = await assertSucceeds(getDocs(collection(db(PARENT), `families/${FID}/members`)));
    if (members.size !== 2) throw new Error(`expected 2 members, got ${members.size}`);
    await assertFails(deleteDoc(doc(db(PARENT), `families/${FID}/members/${STRANGER}`)));
  });

  test("leaves by deleting its own membership", async () => {
    await createFamily();
    await assertSucceeds(joinAsParent());
    await assertSucceeds(deleteDoc(doc(db(PARENT), `families/${FID}/members/${PARENT}`)));
    await assertFails(getDocs(collection(db(PARENT), `families/${FID}/data`)));
  });
});

describe("anyone else", () => {
  test("reads nothing and writes nothing", async () => {
    await createFamily();
    const stranger = db(STRANGER);
    await assertFails(getDoc(doc(stranger, `families/${FID}`)));
    await assertFails(getDocs(collection(stranger, `families/${FID}/data`)));
    await assertFails(getDocs(collection(stranger, "families")));
    await assertFails(getDocs(collection(stranger, `families/${FID}/members`)));
    await assertFails(setDoc(doc(stranger, `families/${FID}/data/state`), sealed()));
    await assertFails(getDoc(doc(env.unauthenticatedContext().firestore(), `families/${FID}/data/state`)));
  });

  test("can't join a family that no longer exists", async () => {
    await assertFails(joinAsParent());
  });
});
