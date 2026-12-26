export function validateName(value, label) {
    const name = value.trim();

    if (!name) {
        return `${label} alanı zorunludur.`;
    }

    if (name.length < 2 || name.length > 50) {
        return `${label} 2 ile 50 karakter arasında olmalıdır.`;
    }

    return "";
}

export function validateEmail(value) {
    const email = value.trim();

    if (!email) {
        return "E-posta alanı zorunludur.";
    }

    if (email.length > 150) {
        return "E-posta en fazla 150 karakter olabilir.";
    }

    if (!/^[^\s@]+@[^\s@]+$/.test(email)) {
        return "Geçerli bir e-posta adresi giriniz.";
    }

    return "";
}

export function validateLoginPassword(value) {
    if (!value.trim()) {
        return "Parola alanı zorunludur.";
    }

    return "";
}

export function validatePassword(value) {
    if (!value.trim()) {
        return "Parola alanı zorunludur.";
    }

    if ([...value].length < 8) {
        return "Parola en az 8 karakter olmalıdır.";
    }

    if (new TextEncoder().encode(value).length > 72) {
        return "Parola 72 baytı aşmamalıdır.";
    }

    if (!/\p{Lu}/u.test(value)) {
        return "Parola en az bir büyük harf içermelidir.";
    }

    if (!/\p{Ll}/u.test(value)) {
        return "Parola en az bir küçük harf içermelidir.";
    }

    if (!/\p{Nd}/u.test(value)) {
        return "Parola en az bir rakam içermelidir.";
    }

    return "";
}

export function validateConfirmPassword(password, confirmation) {
    if (!confirmation) {
        return "Parolanızı tekrar giriniz.";
    }

    if (password !== confirmation) {
        return "Parolalar eşleşmiyor.";
    }

    return "";
}

export function setFieldError(fieldId, message) {
    const input = document.getElementById(fieldId);

    const error = document.getElementById(`${fieldId}Error`);

    if (!input || !error) {
        return;
    }

    error.textContent = message;

    input.setAttribute(
        "aria-invalid",
        message ? "true" : "false"
    );
}

export function clearFieldError(fieldId) {
    setFieldError(fieldId, "");
}

export function clearFormErrors(form) {
    form.querySelectorAll("input").forEach(input => {
        clearFieldError(input.id);
    });
}

export function showMessage(message, type = "error") {
    const element = document.getElementById("formMessage");

    if (!element) {
        return;
    }

    element.textContent = message;

    element.className = type === "success"
        ? "alert alert-success"
        : "alert alert-error";

    element.hidden = false;
}

export function hideMessage() {
    const element = document.getElementById("formMessage");

    if (element) {
        element.hidden = true;
        element.textContent = "";
    }
}