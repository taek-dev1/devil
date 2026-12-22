export class RoomApiError extends Error {
    constructor(message, status) {
        super(message);
        this.name = 'RoomApiError';
        this.status = status;
    }
}

async function readResponse(response) {
    if (response.status === 204) {
        return null;
    }

    const data = await response.json().catch(() => null);

    if (!response.ok) {
        throw new RoomApiError(
            data?.message || `요청에 실패했습니다. (${response.status})`,
            response.status
        );
    }

    if (data === null) {
        throw new RoomApiError(
            '서버 응답을 확인할 수 없습니다.',
            response.status
        );
    }

    return data;
}

async function getCsrfToken(signal) {
    const response = await fetch('/api/auth/csrf', {
        credentials: 'same-origin',
        cache: 'no-store',
        redirect: 'error',
        signal,
    });

    const csrf = await readResponse(response);

    if (!csrf.headerName || !csrf.token) {
        throw new Error('CSRF 토큰 조회에 실패했습니다.');
    }

    return csrf;
}

async function request(path, {
    method = 'GET',
    body,
    signal,
} = {}) {
    const headers = {
        Accept: 'application/json',
    };

    if (body !== undefined) {
        headers['Content-Type'] = 'application/json';
    }

    if (method !== 'GET') {
        const csrf = await getCsrfToken(signal);
        headers[csrf.headerName] = csrf.token;
    }

    const response = await fetch(path, {
        method,
        headers,
        credentials: 'same-origin',
        cache: 'no-store',
        redirect: 'error',
        signal,
        body: body === undefined ? undefined : JSON.stringify(body),
    });

    return readResponse(response);
}

function roomPath(roomId) {
    return `/api/rooms/${encodeURIComponent(roomId)}`;
}

export const roomApi = {
    list(gameId, signal) {
        return request(
            `/api/rooms?gameId=${encodeURIComponent(gameId)}`,
            { signal }
        );
    },

    get(roomId, signal) {
        return request(roomPath(roomId), { signal });
    },

    create(data) {
        return request('/api/rooms', {
            method: 'POST',
            body: data,
        });
    },

    join(roomId, inviteCode = null) {
        return request(`${roomPath(roomId)}/join`, {
            method: 'POST',
            body: { inviteCode },
        });
    },

    leave(roomId) {
        return request(`${roomPath(roomId)}/leave`, {
            method: 'POST',
        });
    },

    updateSettings(roomId, settings) {
        return request(`${roomPath(roomId)}/settings`, {
            method: 'PATCH',
            body: settings,
        });
    },

    start(roomId) {
        return request(`${roomPath(roomId)}/start`, {
            method: 'POST',
        });
    },
};