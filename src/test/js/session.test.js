import { test, beforeEach } from "node:test";
import assert from "node:assert/strict";

import {
    saveSession,
    getToken,
    getCurrentUser,
    hasSession,
    clearSession,
    getDashboardPath
} from "../../main/resources/static/js/session.js";

const user = {
    id: 1,
    role: "STUDENT",
    firstName: "Ayşe"
};

const session = {
    accessToken: "test-token",
    user
};

beforeEach(() => {
    const data = new Map();

    Object.defineProperty(globalThis, "sessionStorage", {
        configurable: true,
        value: {
            getItem: key => data.get(key) ?? null,
            setItem: (key, value) => data.set(key, String(value)),
            removeItem: key => data.delete(key)
        }
    });
});

test("Başlangıçta oturum yok", () => {
    assert.equal(getToken(), null);
    assert.equal(getCurrentUser(), null);
    assert.equal(hasSession(), false);
});

test("Oturum kaydedilir ve kullanıcı geri okunur", () => {
    saveSession(session);

    assert.equal(getToken(), "test-token");
    assert.deepEqual(getCurrentUser(), user);
    assert.equal(hasSession(), true);
});

test("Bozuk kullanıcı verisinde token da temizlenir", () => {
    saveSession(session);

    sessionStorage.setItem("bulteslim_user", "{");

    assert.equal(getCurrentUser(), null);
    assert.equal(getToken(), null);
    assert.equal(
        sessionStorage.getItem("bulteslim_user"),
        null
    );
});

test("Çıkış diğer uygulama verilerini korur", () => {
    sessionStorage.setItem("tema", "mavi");

    saveSession(session);
    clearSession();

    assert.equal(getToken(), null);
    assert.equal(getCurrentUser(), null);
    assert.equal(sessionStorage.getItem("tema"), "mavi");
});

for (const input of [
    null,
    {},
    { user },
    { accessToken: "x" }
]) {
    test("Eksik oturum reddedilir " + JSON.stringify(input), () => {
        assert.throws(
            () => saveSession(input),
            /Geçersiz oturum/
        );

        assert.equal(getToken(), null);
        assert.equal(getCurrentUser(), null);
    });
}

for (const [role, path] of [
    ["STUDENT", "/dashboard.html"],
    ["STAFF", "/staff-dashboard.html"],
    ["ADMIN", "/admin-dashboard.html"],
    ["UNKNOWN", "/login.html"]
]) {
    test(role + " yönlendirmesi", () => {
        assert.equal(getDashboardPath(role), path);
    });
}