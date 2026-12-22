import { test } from 'node:test';
import assert from 'node:assert/strict';
import { roomApi, RoomApiError } from './roomApi.js';

function jsonResponse(data, status = 200) {
    return new Response(JSON.stringify(data), {
        status,
        headers: { 'Content-Type': 'application/json' },
    });
}

test('대전방 목록 조회', async (t) => {
    const mock = t.mock.method(globalThis, 'fetch', async () =>
        jsonResponse([{ roomId: 'room-1' }])
    );

    const rooms = await roomApi.list('blind-omok');

    assert.equal(rooms.length, 1);
    assert.equal(
        mock.mock.calls[0].arguments[0],
        '/api/rooms?gameId=blind-omok'
    );
});

test('방 생성 시 CSRF 토큰 전달', async (t) => {
    const mock = t.mock.method(globalThis, 'fetch', async (url) => {
        if (url === '/api/auth/csrf') {
            return jsonResponse({
                headerName: 'X-CSRF-TOKEN',
                token: 'test-token',
            });
        }

        return jsonResponse({ roomId: 'room-1' }, 201);
    });

    await roomApi.create({
        gameId: 'blind-omok',
        roomName: '테스트 방',
        visibility: 'PUBLIC',
        settings: {
            turnTimeLimit: 'THIRTY_SECONDS',
            hintEnabled: true,
        },
    });

    const options = mock.mock.calls[1].arguments[1];

    assert.equal(options.method, 'POST');
    assert.equal(options.headers['X-CSRF-TOKEN'], 'test-token');
});

test('서버 오류 처리', async (t) => {
    t.mock.method(globalThis, 'fetch', async () =>
        jsonResponse({ message: '존재하지 않는 대전방입니다.' }, 404)
    );

    await assert.rejects(
        () => roomApi.get('unknown'),
        (error) =>
            error instanceof RoomApiError && error.status === 404
    );
});