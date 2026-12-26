import {
    apiRequest,
    ApiError
} from "./api.js";

import {
    saveSession,
    clearSession
} from "./session.js";

import {
    validateName,
    validateEmail,
    validateLoginPassword,
    validatePassword,
    validateConfirmPassword,
    setFieldError,
    clearFieldError,
    clearFormErrors,
    showMessage,
    hideMessage
} from "./validation.js";

const loginForm = document.getElementById("loginForm");

const registerForm = document.getElementById("registerForm");

function initializePasswordToggles() {
    const buttons = document.querySelectorAll(
        "[data-password-toggle]"
    );

    buttons.forEach(button => {
        button.addEventListener("click", () => {
            const input = document.getElementById(
                button.dataset.passwordToggle
            );

            if (!input) {
                return;
            }

            const visible = input.type === "password";

            input.type = visible ? "text" : "password";

            button.textContent = visible
                ? "Gizle"
                : "Göster";

            button.setAttribute(
                "aria-pressed",
                String(visible)
            );
        });
    });
}

function initializeInputs(form) {
    form.querySelectorAll("input").forEach(input => {
        input.addEventListener("input", () => {
            clearFieldError(input.id);
            hideMessage();

            if (input.id === "password" && registerForm) {
                clearFieldError("confirmPassword");
            }
        });
    });
}

function displayErrors(errors) {
    let firstInvalid = null;

    Object.entries(errors).forEach(([field, message]) => {
        if (message) {
            setFieldError(field, message);

            if (!firstInvalid) {
                firstInvalid = document.getElementById(field);
            }
        }
    });

    if (firstInvalid) {
        firstInvalid.focus();
        return true;
    }

    return false;
}

function handleError(error) {
    if (error instanceof ApiError) {
        const fields = error.fieldErrors;

        if (fields && Object.keys(fields).length > 0) {
            displayErrors(fields);
        }

        if (error.code === "EMAIL_ALREADY_EXISTS") {
            setFieldError("email", error.message);
            document.getElementById("email")?.focus();
        }

        showMessage(error.message);

        return;
    }

    showMessage(
        "Beklenmeyen bir hata oluştu. Lütfen tekrar deneyin."
    );
}

function setLoading(button, loading, normalText) {
    button.disabled = loading;

    button.setAttribute(
        "aria-busy",
        String(loading)
    );

    button.textContent = loading
        ? "Lütfen bekleyin..."
        : normalText;
}

async function handleLogin(event) {
    event.preventDefault();

    clearFormErrors(loginForm);
    hideMessage();

    const email = document.getElementById("email")
        .value.trim();

    const password = document.getElementById("password")
        .value;

    const errors = {
        email: validateEmail(email),
        password: validateLoginPassword(password)
    };

    if (displayErrors(errors)) {
        return;
    }

    const button = document.getElementById("loginButton");

    if (button.disabled) {
        return;
    }

    setLoading(button, true, "Giriş Yap");

    try {
        const response = await apiRequest(
            "/auth/login",
            {
                method: "POST",
                authenticated: false,
                body: {
                    email,
                    password
                }
            }
        );

        saveSession(response);

        loginForm.reset();

        showMessage(
            `Hoş geldin ${response.user.firstName}! Giriş başarılı.`,
            "success"
        );

    } catch (error) {
        handleError(error);
    } finally {
        setLoading(button, false, "Giriş Yap");
    }
}

async function handleRegister(event) {
    event.preventDefault();

    clearFormErrors(registerForm);
    hideMessage();

    const firstName = document.getElementById("firstName")
        .value.trim();

    const lastName = document.getElementById("lastName")
        .value.trim();

    const email = document.getElementById("email")
        .value.trim();

    const password = document.getElementById("password")
        .value;

    const confirmation =
        document.getElementById("confirmPassword").value;

    const errors = {
        firstName: validateName(firstName, "Ad"),
        lastName: validateName(lastName, "Soyad"),
        email: validateEmail(email),
        password: validatePassword(password),
        confirmPassword: validateConfirmPassword(
            password,
            confirmation
        )
    };

    if (displayErrors(errors)) {
        return;
    }

    const button = document.getElementById("registerButton");

    if (button.disabled) {
        return;
    }

    setLoading(button, true, "Kayıt Ol");

    let registered = false;

    try {
        await apiRequest(
            "/auth/register",
            {
                method: "POST",
                authenticated: false,
                body: {
                    firstName,
                    lastName,
                    email,
                    password
                }
            }
        );

        registered = true;

        registerForm.reset();

        showMessage(
            "Hesabınız oluşturuldu. Giriş ekranına yönlendiriliyorsunuz.",
            "success"
        );

        setTimeout(() => {
            window.location.replace("/login.html");
        }, 1500);

    } catch (error) {
        handleError(error);
    } finally {
        if (!registered) {
            setLoading(button, false, "Kayıt Ol");
        }
    }
}

export async function logout() {
    try {
        await apiRequest(
            "/auth/logout",
            {
                method: "POST"
            }
        );
    } finally {
        clearSession();
        window.location.replace("/login.html");
    }
}

initializePasswordToggles();

if (loginForm) {
    loginForm.noValidate = true;

    initializeInputs(loginForm);

    loginForm.addEventListener("submit", handleLogin);

    document.getElementById("loginButton").disabled = false;
}

if (registerForm) {
    initializeInputs(registerForm);

    registerForm.addEventListener("submit", handleRegister);

    document.getElementById("registerButton").disabled = false;
}