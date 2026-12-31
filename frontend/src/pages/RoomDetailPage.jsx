import { useEffect, useState } from 'react';
import {
    Link,
    useNavigate,
    useOutletContext,
    useParams,
} from 'react-router';
import { RefreshCw } from 'lucide-react';
import { roomApi } from '../api/roomApi';
import './RoomListPage.css';

const timeLabels = {
    THIRTY_SECONDS: '30초',
    SIXTY_SECONDS: '60초',
    NINETY_SECONDS: '90초',
    UNLIMITED: '무제한',
};

const statusLabels = {
    WAITING: '대기 중',
    PLAYING: '게임 중',
    FINISHED: '종료',
};

export default function RoomDetailPage() {
    const game = useOutletContext();
    const { roomId } = useParams();
    const navigate = useNavigate();

    const [refreshKey, setRefreshKey] = useState(0);
    const [result, setResult] = useState(null);
    const [leaving, setLeaving] = useState(false);
    const [leaveError, setLeaveError] = useState(null);
    const [inviteCopyStatus, setInviteCopyStatus] = useState(null);
    const [editingSettings, setEditingSettings] = useState(false);
    const [savingSettings, setSavingSettings] = useState(false);
    const [settingsError, setSettingsError] = useState(null);
    const [startingGame, setStartingGame] = useState(false);
    const [startError, setStartError] = useState(null);

    const enabled = game.id === 'blind-omok'
        && game.availableModes?.includes('player');

    const listPath = `/games/${game.id}/rooms`;
    const requestKey = `${roomId}:${refreshKey}`;

    const currentResult = result?.roomId === roomId
        ? result
        : null;

    const loading = currentResult === null;

    const refreshing = !loading
        && currentResult.key !== requestKey;

    // 대전방 정보 조회
    useEffect(() => {
        if (!enabled) return;

        const controller = new AbortController();

        roomApi.get(roomId, controller.signal)
            .then((room) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        roomId,
                        room,
                        error: null,
                    });
                }
            })
            .catch((error) => {
                if (!controller.signal.aborted) {
                    setResult({
                        key: requestKey,
                        roomId,
                        room: null,
                        error: error.message,
                    });
                }
            });

        return () => controller.abort();
    }, [enabled, roomId, requestKey]);

    const room = currentResult?.room;

    const joined = Boolean(
        enabled
        && room?.roomId === roomId
        && room?.joined
        && room.gameId === game.id
    );

    // WebSocket 연결 및 대전방 변경 알림 수신
    useEffect(() => {
        if (!joined) return;

        const protocol = window.location.protocol === 'https:'
            ? 'wss:'
            : 'ws:';

        const socket = new WebSocket(
            `${protocol}//${window.location.host}/ws/rooms/${encodeURIComponent(roomId)}`
        );

        let disposed = false;

        socket.onmessage = (event) => {
            if (disposed) return;

            try {
                const message = JSON.parse(event.data);

                if (
                    message.type === 'CONNECTED' ||
                    message.type === 'ROOM_CHANGED'
                ) {
                    setRefreshKey((key) => key + 1);
                }
            } catch {
                console.warn('WebSocket 메시지를 읽을 수 없습니다.');
            }
        };

        socket.onerror = () => {
            if (!disposed) {
                console.warn('대전방 실시간 연결에 실패했습니다.');
            }
        };

        socket.onclose = () => {
            if (!disposed) {
                setRefreshKey((key) => key + 1);
            }
        };

        return () => {
            disposed = true;

            socket.onmessage = null;
            socket.onerror = null;
            socket.onclose = null;

            socket.close();
        };
    }, [joined, roomId]);

    const inviteLink =
        `${window.location.origin}${listPath}?invite=${encodeURIComponent(roomId)}`;

    const handleCopyInviteLink = async () => {
        try {
            await navigator.clipboard.writeText(inviteLink);
            setInviteCopyStatus('success');
        } catch {
            setInviteCopyStatus('failed');
        }
    };

    const canEditSettings = joined
        && room.host
        && room.status === 'WAITING';

    const handleUpdateSettings = async (event) => {
        event.preventDefault();

        if (
            !canEditSettings ||
            refreshing ||
            savingSettings ||
            leaving ||
            startingGame
        ) return;

        const form = new FormData(event.currentTarget);

        const settings = {
            turnTimeLimit: form.get('turnTimeLimit'),
            hintEnabled: form.get('hintEnabled') === 'on',
        };

        setSavingSettings(true);
        setSettingsError(null);

        try {
            await roomApi.updateSettings(roomId, settings);

            setEditingSettings(false);
            setRefreshKey((key) => key + 1);
        } catch (error) {
            setSettingsError(
                error.message || '설정 변경에 실패했습니다.'
            );
        } finally {
            setSavingSettings(false);
        }
    };

    const canStartGame = joined
        && !refreshing
        && room.host
        && room.status === 'WAITING'
        && room.players.length === 2;

    const handleStartGame = async () => {
        if (
            !canStartGame ||
            startingGame ||
            leaving ||
            savingSettings ||
            editingSettings
        ) return;

        setStartingGame(true);
        setStartError(null);

        try {
            await roomApi.start(roomId);

            setRefreshKey((key) => key + 1);
        } catch (error) {
            setStartError(
                error.message || '게임 시작에 실패했습니다.'
            );
        } finally {
            setStartingGame(false);
        }
    };

    const handleLeave = async () => {
        if (
            leaving ||
            savingSettings ||
            startingGame ||
            loading ||
            refreshing ||
            !joined ||
            room.status !== 'WAITING'
        ) return;

        if (room.host) {
            const confirmed = window.confirm(
                '방장이 나가면 대전방이 삭제됩니다. 나가시겠습니까?'
            );

            if (!confirmed) return;
        }

        setLeaving(true);
        setLeaveError(null);

        try {
            await roomApi.leave(roomId);

            navigate(listPath, { replace: true });
        } catch (error) {
            setLeaveError(
                error.message || '대전방 퇴장에 실패했습니다.'
            );
        } finally {
            setLeaving(false);
        }
    };

    return (
        <main className="page-content game-page">
            {joined ? (
                <button
                    className="ui-button game-back-link"
                    type="button"
                    disabled={
                        loading ||
                        refreshing ||
                        leaving ||
                        savingSettings ||
                        startingGame ||
                        room.status !== 'WAITING'
                    }
                    onClick={handleLeave}
                >
                    {leaving ? '나가는 중...' : '대전방 나가기'}
                </button>
            ) : (
                <Link
                    className="ui-button game-back-link"
                    to={listPath}
                >
                    대전방 목록 보기
                </Link>
            )}

            <div className="room-list-heading">
                <div>
                    <h1>{game.title}</h1>
                    <p>대전방</p>
                </div>

                <button
                    className="ui-button"
                    type="button"
                    disabled={
                        !enabled ||
                        loading ||
                        refreshing ||
                        leaving ||
                        savingSettings ||
                        startingGame
                    }
                    onClick={() => setRefreshKey((key) => key + 1)}
                >
                    <RefreshCw size={16} />
                    새로고침
                </button>
            </div>

            {leaveError && (
                <p className="ui-card room-action-error" role="alert">
                    {leaveError}
                </p>
            )}

            {!enabled ? (
                <p className="ui-card room-list-notice">
                    이용할 수 없는 대전방입니다.
                </p>
            ) : loading ? (
                <p className="ui-card room-list-notice">
                    대전방 정보를 불러오는 중입니다.
                </p>
            ) : currentResult.error ? (
                <p className="ui-card room-list-notice" role="alert">
                    {currentResult.error}
                </p>
            ) : !joined ? (
                <p className="ui-card room-list-notice">
                    참여 중인 대전방이 아닙니다.
                </p>
            ) : (
                <div className="room-list">
                    <section className="ui-card room-list-item">
                        <div className="room-list-item-heading">
                            <h2>{room.roomName}</h2>

                            <span
                                className="room-state"
                                data-status={room.status}
                            >
                                {statusLabels[room.status]}
                            </span>
                        </div>

                        <div className="room-list-details">
                            <span>
                                {room.visibility === 'PUBLIC'
                                    ? '공개방'
                                    : '비공개방'}
                            </span>
                            <span>
                                제한시간 {timeLabels[room.settings.turnTimeLimit]}
                            </span>
                            <span>
                                힌트 {room.settings.hintEnabled ? 'ON' : 'OFF'}
                            </span>
                        </div>

                        {canEditSettings && !editingSettings && (
                            <button
                                className="ui-button"
                                type="button"
                                disabled={
                                    refreshing ||
                                    leaving ||
                                    savingSettings ||
                                    startingGame
                                }
                                onClick={() => {
                                    setSettingsError(null);
                                    setEditingSettings(true);
                                }}
                            >
                                설정 변경
                            </button>
                        )}

                        {room.host && room.inviteCode && (
                            <>
                                <p>초대 코드: {room.inviteCode}</p>

                                <button
                                    className="ui-button"
                                    type="button"
                                    onClick={handleCopyInviteLink}
                                >
                                    초대 링크 복사
                                </button>

                                {inviteCopyStatus === 'success' && (
                                    <p role="status">
                                        초대 링크가 복사되었습니다.
                                    </p>
                                )}

                                {inviteCopyStatus === 'failed' && (
                                    <>
                                        <p>아래 링크를 직접 복사해 주세요.</p>
                                        <input
                                            aria-label="초대 링크"
                                            value={inviteLink}
                                            readOnly
                                            onFocus={(event) => event.target.select()}
                                            style={{ width: '100%' }}
                                        />
                                    </>
                                )}
                            </>
                        )}
                    </section>

                    {canEditSettings && editingSettings && (
                        <form
                            className="ui-card room-entry-form"
                            onSubmit={handleUpdateSettings}
                        >
                            <h2>대전방 설정 변경</h2>

                            <label>
                                턴 제한시간
                                <select
                                    name="turnTimeLimit"
                                    defaultValue={room.settings.turnTimeLimit}
                                    disabled={savingSettings}
                                >
                                    {Object.entries(timeLabels).map(([value, label]) => (
                                        <option key={value} value={value}>
                                            {label}
                                        </option>
                                    ))}
                                </select>
                            </label>

                            <label className="room-checkbox">
                                <input
                                    type="checkbox"
                                    name="hintEnabled"
                                    defaultChecked={room.settings.hintEnabled}
                                    disabled={savingSettings}
                                />
                                힌트 사용
                            </label>

                            {settingsError && (
                                <p className="room-action-error" role="alert">
                                    {settingsError}
                                </p>
                            )}

                            <div className="room-form-actions">
                                <button
                                    className="ui-button"
                                    type="button"
                                    disabled={savingSettings}
                                    onClick={() => {
                                        setEditingSettings(false);
                                        setSettingsError(null);
                                    }}
                                >
                                    취소
                                </button>

                                <button
                                    className="ui-button"
                                    type="submit"
                                    disabled={
                                        refreshing ||
                                        savingSettings ||
                                        leaving
                                    }
                                >
                                    {savingSettings ? '저장 중...' : '저장하기'}
                                </button>
                            </div>
                        </form>
                    )}

                    <section className="ui-card room-list-item">
                        <h2>참여자 {room.players.length}/2</h2>

                        {room.players.map((player, index) => (
                            <p key={index}>
                                {player.displayName}
                                {player.host && ' (방장)'}
                                {player.me && ' (나)'}
                                {player.guest && ' (비회원)'}
                            </p>
                        ))}

                        {room.players.length < 2 && (
                            <p>상대방 입장 대기 중...</p>
                        )}

                        {room.host && room.status === 'WAITING' && (
                            <button
                                className="ui-button"
                                type="button"
                                disabled={
                                    !canStartGame ||
                                    startingGame ||
                                    leaving ||
                                    savingSettings ||
                                    editingSettings
                                }
                                onClick={handleStartGame}
                            >
                                {startingGame ? '시작 중...' : '게임 시작'}
                            </button>
                        )}

                        {room.status === 'PLAYING' && (
                            <p role="status">
                                게임이 시작되었습니다.
                            </p>
                        )}

                        {startError && (
                            <p className="room-action-error" role="alert">
                                {startError}
                            </p>
                        )}
                    </section>
                </div>
            )}
        </main>
    );
}