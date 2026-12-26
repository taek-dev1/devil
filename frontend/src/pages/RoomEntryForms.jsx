export function CreateRoomForm({ gameId, pending, onCreate, onCancel }) {
    const handleSubmit = (event) => {
        event.preventDefault();

        const form = new FormData(event.currentTarget);

        onCreate({
            gameId,
            roomName: form.get('roomName').trim(),
            visibility: form.get('visibility'),
            settings: {
                turnTimeLimit: form.get('turnTimeLimit'),
                hintEnabled: form.get('hintEnabled') === 'on',
            },
        });
    };

    return (
        <form
            className="ui-card room-entry-form"
            onSubmit={handleSubmit}
        >
            <h2>대전방 생성</h2>

            <label>
                방 이름
                <input
                    name="roomName"
                    placeholder="방 이름을 입력하세요"
                    required
                />
            </label>

            <label>
                공개 여부
                <select name="visibility" defaultValue="PUBLIC">
                    <option value="PUBLIC">공개방</option>
                    <option value="PRIVATE">비공개방</option>
                </select>
            </label>

            <label>
                턴 제한시간
                <select
                    name="turnTimeLimit"
                    defaultValue="THIRTY_SECONDS"
                >
                    <option value="THIRTY_SECONDS">30초</option>
                    <option value="SIXTY_SECONDS">60초</option>
                    <option value="NINETY_SECONDS">90초</option>
                    <option value="UNLIMITED">무제한</option>
                </select>
            </label>

            <label className="room-checkbox">
                <input
                    type="checkbox"
                    name="hintEnabled"
                    defaultChecked
                />
                힌트 사용
            </label>

            <div className="room-form-actions">
                <button
                    className="ui-button"
                    type="button"
                    disabled={pending}
                    onClick={onCancel}
                >
                    취소
                </button>

                <button
                    className="ui-button"
                    type="submit"
                    disabled={pending}
                >
                    {pending ? '생성 중...' : '방 만들기'}
                </button>
            </div>
        </form>
    );
}
export function PrivateRoomJoinForm({
                                        inviteRoomId = '',
                                        pending,
                                        onJoin,
                                        onCancel,
                                    }) {
    const handleSubmit = (event) => {
        event.preventDefault();

        const form = new FormData(event.currentTarget);

        onJoin(
            inviteRoomId || form.get('roomId').trim(),
            form.get('inviteCode').trim()
        );
    };

    return (
        <form
            className="ui-card room-entry-form"
            onSubmit={handleSubmit}
        >
            <h2>비공개방 입장</h2>

            {!inviteRoomId && (
                <label>
                    방 ID
                    <input
                        name="roomId"
                        placeholder="방 ID를 입력하세요"
                        required
                    />
                </label>
            )}

            <label>
                초대 코드
                <input
                    name="inviteCode"
                    placeholder="초대 코드를 입력하세요"
                    required
                />
            </label>

            <div className="room-form-actions">
                <button
                    className="ui-button"
                    type="button"
                    disabled={pending}
                    onClick={onCancel}
                >
                    취소
                </button>

                <button
                    className="ui-button"
                    type="submit"
                    disabled={pending}
                >
                    {pending ? '입장 중...' : '입장하기'}
                </button>
            </div>
        </form>
    );
}