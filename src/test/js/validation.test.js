import test from "node:test";
import assert from "node:assert/strict";

import {
    validateName,
    validateEmail,
    validateLoginPassword,
    validatePassword,
    validateConfirmPassword
} from "../../main/resources/static/js/validation.js";

const validNames = [
    "Ali",
    "Zeynep",
    "Ayşe",
    "Çağrı",
    "Ömer",
    "İbrahim",
    "Şule",
    "Ah",
    "A".repeat(49),
    "A".repeat(50),
    "  Zeynep  "
];

for (const name of validNames) {
    test(`Geçerli ad kabul edilmeli: ${name}`, () => {
        assert.equal(validateName(name, "Ad"), "");
    });
}

const emptyNames = [
    "",
    " ",
    "     ",
    "\t",
    "\n",
    "\r\n"
];

for (const name of emptyNames) {
    test(`Boş ad reddedilmeli: ${JSON.stringify(name)}`, () => {
        assert.equal(
            validateName(name, "Ad"),
            "Ad alanı zorunludur."
        );
    });
}

for (const length of [1, 51, 52, 100]) {
    test(`Geçersiz ad uzunluğu reddedilmeli: ${length}`, () => {
        assert.equal(
            validateName("A".repeat(length), "Ad"),
            "Ad 2 ile 50 karakter arasında olmalıdır."
        );
    });
}

for (const length of [2, 3, 49, 50]) {
    test(`Geçerli soyad uzunluğu: ${length}`, () => {
        assert.equal(
            validateName("B".repeat(length), "Soyad"),
            ""
        );
    });
}

test("Dış boşluklar ad uzunluğuna dahil edilmemeli", () => {
    assert.equal(
        validateName("  A  ", "Ad"),
        "Ad 2 ile 50 karakter arasında olmalıdır."
    );
});

test("Soyad zorunluluk mesajı doğru olmalı", () => {
    assert.equal(
        validateName("", "Soyad"),
        "Soyad alanı zorunludur."
    );
});

const validEmails = [
    "zeynep@example.com",
    "student@inonu.edu.tr",
    "test.user@example.com",
    "test+student@example.com",
    "TEST@EXAMPLE.COM",
    "  test@example.com  "
];

for (const email of validEmails) {
    test(`Geçerli e-posta kabul edilmeli: ${email}`, () => {
        assert.equal(validateEmail(email), "");
    });
}

const invalidEmails = [
    "zeynep",
    "example.com",
    "@example.com",
    "test@",
    "test@@example.com",
    "test user@example.com",
    "test@exa mple.com",
    "test@example@com",
    "test\nuser@example.com"
];

for (const email of invalidEmails) {
    test(`Geçersiz e-posta reddedilmeli: ${email}`, () => {
        assert.equal(
            validateEmail(email),
            "Geçerli bir e-posta adresi giriniz."
        );
    });
}

for (const email of ["", " ", "\t", "\n"]) {
    test(`Boş e-posta reddedilmeli: ${JSON.stringify(email)}`, () => {
        assert.equal(
            validateEmail(email),
            "E-posta alanı zorunludur."
        );
    });
}

for (const length of [149, 150]) {
    test(`E-posta uzunluk sınırı kabul edilmeli: ${length}`, () => {
        const suffix = "@example.com";

        const email =
            "a".repeat(length - suffix.length) + suffix;

        assert.equal(email.length, length);

        assert.equal(validateEmail(email), "");
    });
}

for (const length of [151, 152, 200]) {
    test(`Uzun e-posta reddedilmeli: ${length}`, () => {
        const suffix = "@example.com";

        const email =
            "a".repeat(length - suffix.length) + suffix;

        assert.equal(
            validateEmail(email),
            "E-posta en fazla 150 karakter olabilir."
        );
    });
}

const validPasswords = [
    "Test1234",
    "Password1",
    "Zeynep2026",
    "Abcdefg1",
    "Şifre123",
    "Çalışma1",
    "Abc123!@",
    "A1abcdef",
    "Aa1" + "x".repeat(69)
];

for (const password of validPasswords) {
    test(`Geçerli parola kabul edilmeli: ${password.length}`, () => {
        assert.equal(validatePassword(password), "");
    });
}

for (const password of ["", " ", "    ", "\t", "\n"]) {
    test(`Boş parola reddedilmeli: ${JSON.stringify(password)}`, () => {
        assert.equal(
            validatePassword(password),
            "Parola alanı zorunludur."
        );
    });
}

for (const password of ["A1a", "Test12", "Test123"]) {
    test(`Kısa parola reddedilmeli: ${password.length}`, () => {
        assert.equal(
            validatePassword(password),
            "Parola en az 8 karakter olmalıdır."
        );
    });
}

test("Büyük harf içermeyen parola reddedilmeli", () => {
    assert.equal(
        validatePassword("abcdefg1"),
        "Parola en az bir büyük harf içermelidir."
    );
});

test("Küçük harf içermeyen parola reddedilmeli", () => {
    assert.equal(
        validatePassword("ABCDEFG1"),
        "Parola en az bir küçük harf içermelidir."
    );
});

test("Rakam içermeyen parola reddedilmeli", () => {
    assert.equal(
        validatePassword("Abcdefgh"),
        "Parola en az bir rakam içermelidir."
    );
});

for (const bytes of [71, 72]) {
    test(`${bytes} bayt parola kabul edilmeli`, () => {
        const password = "Aa1" + "x".repeat(bytes - 3);

        assert.equal(
            new TextEncoder().encode(password).length,
            bytes
        );

        assert.equal(validatePassword(password), "");
    });
}

for (const bytes of [73, 74, 100]) {
    test(`${bytes} bayt parola reddedilmeli`, () => {
        const password = "Aa1" + "x".repeat(bytes - 3);

        assert.equal(
            validatePassword(password),
            "Parola 72 baytı aşmamalıdır."
        );
    });
}

test("Türkçe karakterlerin UTF-8 bayt uzunluğu hesaplanmalı", () => {
    const password = "Aa1" + "ş".repeat(35);

    assert.equal(
        new TextEncoder().encode(password).length,
        73
    );

    assert.equal(
        validatePassword(password),
        "Parola 72 baytı aşmamalıdır."
    );
});

test("72 baytlık Türkçe karakterli parola kabul edilmeli", () => {
    const password = "Aa1x" + "ş".repeat(34);

    assert.equal(
        new TextEncoder().encode(password).length,
        72
    );

    assert.equal(validatePassword(password), "");
});

test("Emoji tek Unicode kod noktası olarak sayılmalı", () => {
    assert.equal(
        validatePassword("Aa1😀😀😀😀"),
        "Parola en az 8 karakter olmalıdır."
    );
});

test("Eşleşen parolalar kabul edilmeli", () => {
    assert.equal(
        validateConfirmPassword("Test1234", "Test1234"),
        ""
    );
});

test("Eşleşmeyen parolalar reddedilmeli", () => {
    assert.equal(
        validateConfirmPassword("Test1234", "Test1235"),
        "Parolalar eşleşmiyor."
    );
});

test("Parola tekrarı büyük küçük harfe duyarlı olmalı", () => {
    assert.equal(
        validateConfirmPassword("Test1234", "test1234"),
        "Parolalar eşleşmiyor."
    );
});

test("Boş parola tekrarı reddedilmeli", () => {
    assert.equal(
        validateConfirmPassword("Test1234", ""),
        "Parolanızı tekrar giriniz."
    );
});

test("Parola tekrarında boşluklar korunmalı", () => {
    assert.equal(
        validateConfirmPassword("Test1234", "Test1234 "),
        "Parolalar eşleşmiyor."
    );
});

for (const password of ["", " ", "\t", "\n"]) {
    test(`Boş giriş parolası reddedilmeli: ${JSON.stringify(password)}`, () => {
        assert.equal(
            validateLoginPassword(password),
            "Parola alanı zorunludur."
        );
    });
}

test("Giriş sırasında dolu parola kabul edilmeli", () => {
    assert.equal(validateLoginPassword("Test1234"), "");
});

test("Giriş sırasında kayıt parola kuralları uygulanmamalı", () => {
    assert.equal(validateLoginPassword("abc"), "");
});