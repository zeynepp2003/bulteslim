import {
    test,
    beforeEach,
    afterEach
} from "node:test";

import assert from "node:assert/strict";

import {
    apiRequest,
    ApiError
} from "../../main/resources/static/js/api.js";

const originalFetch = globalThis.fetch;

let data;
let calls;
let reply;

beforeEach(() => {
    data = new Map([
        ["bulteslim_token", "test-token"],
        ["bulteslim_user", '{"id":1}']
    ]);

    Object.defineProperty(globalThis, "sessionStorage", {
        configurable: true,
        value: {
            getItem: key => data.get(key) ?? null,
            removeItem: key => data.delete(key)
        }
    });

    calls = [];

    reply = Response.json({ id: 1 });

    globalThis.fetch = async (url, options) => {
        calls.push({ url, ...options });
        return reply;
    };
});

afterEach(() => {
    globalThis.fetch = originalFetch;
});

test("GET isteği token ile gönderilir", async () => {
    assert.deepEqual(
        await apiRequest("/users/me"),
        { id: 1 }
    );

    assert.equal(calls[0].url, "/api/users/me");
    assert.equal(calls[0].method, "GET");

    assert.equal(
        calls[0].headers.Authorization,
        "Bearer test-token"
    );

    assert.equal(calls[0].body, undefined);
});

test("Token yoksa ağ isteği yapılmaz", async () => {
    data.delete("bulteslim_token");

    await assert.rejects(
        apiRequest("/users/me"),
        {
            name: "ApiError",
            status: 401,
            code: "UNAUTHORIZED"
        }
    );

    assert.equal(calls.length, 0);
});

test("Giriş isteği JSON gönderir ve token taşımaz", async () => {
    const body = {
        email: "test@example.com",
        password: "Test1234"
    };

    await apiRequest("/auth/login", {
        method: "POST",
        authenticated: false,
        body
    });

    const request = calls[0];

    assert.equal(request.method, "POST");
    assert.equal(request.headers.Authorization, undefined);

    assert.equal(
        request.headers["Content-Type"],
        "application/json"
    );

    assert.deepEqual(JSON.parse(request.body), body);
});

test("FormData için içerik türünü tarayıcı belirler", async () => {
    const body = new FormData();

    await apiRequest("/items/1/photo", {
        method: "POST",
        body
    });

    assert.equal(calls[0].body, body);

    assert.equal(
        calls[0].headers["Content-Type"],
        undefined
    );
});

test("204 yanıtı null döndürür", async () => {
    reply = new Response(null, {
        status: 204
    });

    assert.equal(
        await apiRequest("/auth/logout", {
            method: "POST"
        }),
        null
    );
});

test("Alan hataları korunur", async () => {
    const error = {
        code: "VALIDATION_ERROR",
        message: "Geçersiz bilgi",
        fieldErrors: {
            email: "E-posta zorunlu"
        }
    };

    reply = Response.json(error, {
        status: 400
    });

    await assert.rejects(
        apiRequest("/items"),
        {
            name: "ApiError",
            status: 400,
            ...error
        }
    );
});

for (const authenticated of [true, false]) {
    test(
        "401 oturum davranışı authenticated=" + authenticated,
        async () => {
            reply = new Response(null, {
                status: 401
            });

            const path = authenticated
                ? "/users/me"
                : "/auth/login";

            await assert.rejects(
                apiRequest(path, { authenticated }),
                { status: 401 }
            );

            assert.equal(
                data.has("bulteslim_token"),
                !authenticated
            );

            assert.equal(
                data.has("bulteslim_user"),
                !authenticated
            );
        }
    );
}

test("403 oturumu kapatmaz", async () => {
    reply = new Response(null, {
        status: 403
    });

    await assert.rejects(
        apiRequest("/admin/users"),
        {
            status: 403,
            message: "Bu işlem için yetkiniz bulunmuyor."
        }
    );

    assert.equal(data.size, 2);
});

test("Sunucunun teknik hata mesajı kullanıcıya gösterilmez", async () => {
    reply = Response.json(
        { message: "SQL error" },
        { status: 500 }
    );

    await assert.rejects(
        apiRequest("/items"),
        {
            status: 500,
            message: "Sunucu hatası oluştu. Lütfen tekrar deneyin."
        }
    );
});

test("Bağlantı hatası ApiError olur", async () => {
    globalThis.fetch = async () => {
        throw new TypeError("offline");
    };

    await assert.rejects(
        apiRequest("/items"),
        error =>
            error instanceof ApiError &&
            error.status === 0 &&
            error.code === "NETWORK_ERROR"
    );
});

test("İptal edilen istek ağ hatasına çevrilmez", async () => {
    const abort = new DOMException(
        "İptal",
        "AbortError"
    );

    globalThis.fetch = async () => {
        throw abort;
    };

    await assert.rejects(
        apiRequest("/items"),
        error => error === abort
    );
});