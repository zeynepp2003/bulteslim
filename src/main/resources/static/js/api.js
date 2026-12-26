import {
    getToken,
    clearSession
} from "./session.js";

const API_BASE = "/api";

export class ApiError extends Error {
    constructor(message, status, code, fieldErrors = {}) {
        super(message);

        this.name = "ApiError";
        this.status = status;
        this.code = code;
        this.fieldErrors = fieldErrors;
    }
}

export async function apiRequest(
    endpoint,
    {
        method = "GET",
        body = null,
        authenticated = true,
        signal
    } = {}
) {
    const headers = {
        Accept: "application/json"
    };

    if (authenticated) {
        const token = getToken();

        if (!token) {
            throw new ApiError(
                "Oturum açmanız gerekmektedir.",
                401,
                "UNAUTHORIZED"
            );
        }

        headers.Authorization = `Bearer ${token}`;
    }

    const options = {
        method,
        headers,
        signal
    };

    if (body instanceof FormData) {
        options.body = body;
    } else if (body !== null) {
        headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    let response;

    try {
        response = await fetch(
            `${API_BASE}${endpoint}`,
            options
        );
    } catch (error) {
        if (error.name === "AbortError") {
            throw error;
        }

        throw new ApiError(
            "Sunucuya bağlanılamadı. Bağlantınızı kontrol edin.",
            0,
            "NETWORK_ERROR"
        );
    }

    let data = null;

    const contentType =
        response.headers.get("content-type") || "";

    if (response.status !== 204 &&
        contentType.includes("json")) {

        data = await response.json();
    }

    if (!response.ok) {
        if (response.status === 401 && authenticated) {
            clearSession();
        }

        const messages = {
            400: "Girilen bilgileri kontrol edin.",
            401: "Oturum geçersiz veya süresi dolmuş.",
            403: "Bu işlem için yetkiniz bulunmuyor.",
            404: "İstenen kayıt bulunamadı.",
            409: "İşlem mevcut kayıtla çakışıyor.",
            413: "Dosya boyutu izin verilen sınırı aşıyor.",
            500: "Sunucu hatası oluştu."
        };

        const message = response.status >= 500
            ? "Sunucu hatası oluştu. Lütfen tekrar deneyin."
            : data?.message ||
              messages[response.status] ||
              "İşlem gerçekleştirilemedi.";

        throw new ApiError(
            message,
            response.status,
            data?.code || "API_ERROR",
            data?.fieldErrors || {}
        );
    }

    return data;
}