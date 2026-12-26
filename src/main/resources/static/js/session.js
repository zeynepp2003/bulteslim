const TOKEN_KEY = "bulteslim_token";
const USER_KEY = "bulteslim_user";

export function saveSession(response) {
    if (!response?.accessToken || !response?.user) {
        throw new Error("Geçersiz oturum bilgisi.");
    }

    sessionStorage.setItem(
        TOKEN_KEY,
        response.accessToken
    );

    sessionStorage.setItem(
        USER_KEY,
        JSON.stringify(response.user)
    );
}

export function getToken() {
    return sessionStorage.getItem(TOKEN_KEY);
}

export function getCurrentUser() {
    const user = sessionStorage.getItem(USER_KEY);

    if (!user) {
        return null;
    }

    try {
        return JSON.parse(user);
    } catch {
        clearSession();
        return null;
    }
}

export function clearSession() {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
}

export function hasSession() {
    return Boolean(getToken() && getCurrentUser());
}

export function getDashboardPath(role) {
    switch (role) {
        case "ADMIN":
            return "/admin-dashboard.html";

        case "STAFF":
            return "/staff-dashboard.html";

        case "STUDENT":
            return "/dashboard.html";

        default:
            return "/login.html";
    }
}