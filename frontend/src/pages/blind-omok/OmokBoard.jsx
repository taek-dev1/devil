import { useId, useState } from 'react';
import { STONE_COLORS } from './omokColors';
import { BOARD_SIZE, cellIndex, getVisibleColor } from './omokGame';

const step = 36;
const padding = 34;
const edge = padding + (BOARD_SIZE - 1) * step;
const viewSize = edge + padding;
const intersections = Array.from({ length: BOARD_SIZE }, (_, index) => padding + index * step);
const starPoints = [[3, 3], [3, 11], [7, 7], [11, 3], [11, 11]];
const arrowOffsets = { ArrowUp: [-1, 0], ArrowDown: [1, 0], ArrowLeft: [0, -1], ArrowRight: [0, 1] };

function Stone({ id, row, col, tone, ghost = false, latest = false }) {
    return (
        <g
            className={ghost ? 'omok-stone-preview' : 'omok-stone'}
            transform={`translate(${intersections[col]} ${intersections[row]})`}
            opacity={ghost ? 0.55 : 1}
        >
            <ellipse cy="2.4" rx="15.2" ry="15.1" fill="#4a3527" opacity=".3" />
            <circle r="15.2" fill={`url(#${id}-${tone})`} stroke="#322a22" strokeOpacity=".52" strokeWidth="1" />
            {latest && (
                <g className="omok-last-move" fill="none">
                    <circle r="10.5" stroke="#24202b" strokeWidth="4" />
                    <circle r="10.5" stroke="#f7e3b5" strokeWidth="2" />
                </g>
            )}
        </g>
    );
}

function BoardTargets({ id, board, tone, onPlay }) {
    const [hoveredIndex, setHoveredIndex] = useState(null);
    const showPreview = hoveredIndex !== null && !board[hoveredIndex];

    return (
        <g onPointerLeave={() => setHoveredIndex(null)}>
            {showPreview && (
                <Stone
                    id={id}
                    row={Math.floor(hoveredIndex / BOARD_SIZE)}
                    col={hoveredIndex % BOARD_SIZE}
                    tone={tone}
                    ghost
                />
            )}
            {intersections.map((y, row) => intersections.map((x, col) => {
                const index = cellIndex(row, col);
                return (
                    <rect
                        key={index}
                        className="omok-board-target"
                        x={x - step / 2}
                        y={y - step / 2}
                        width={step}
                        height={step}
                        fill="transparent"
                        data-row={row}
                        data-col={col}
                        onPointerMove={(event) => {
                            if (event.pointerType === 'mouse') setHoveredIndex(index);
                        }}
                        onClick={() => onPlay(row, col)}
                    />
                );
            }))}
        </g>
    );
}

export default function OmokBoard({ moves, revealed, winningLines = [], placement, playing }) {
    const id = useId();
    const [[row, col], setCursor] = useState([7, 7]);
    const latest = moves.at(-1);

    function handleKey(event) {
        const offset = arrowOffsets[event.key];
        if (offset) {
            event.preventDefault();
            setCursor(([r, c]) => [
                Math.max(0, Math.min(BOARD_SIZE - 1, r + offset[0])),
                Math.max(0, Math.min(BOARD_SIZE - 1, c + offset[1])),
            ]);
        } else if (event.key === 'Enter' || event.key === ' ') {
            event.preventDefault();
            if (!event.repeat && placement && !placement.board[cellIndex(row, col)]) placement.onPlay(row, col);
        }
    }

    return (
        <svg
            className="omok-board"
            viewBox={`0 0 ${viewSize} ${viewSize}`}
            role={playing ? 'group' : 'img'}
            tabIndex={playing ? 0 : undefined}
            aria-labelledby={`${id}-title`}
            aria-describedby={playing ? `${id}-keys` : undefined}
            onKeyDown={playing ? handleKey : undefined}
        >
            <title id={`${id}-title`}>15×15 오목판</title>
            {playing && <desc id={`${id}-keys`}>방향키로 교차점을 선택하고 Enter 또는 스페이스바로 착수합니다.</desc>}
            <defs>
                <linearGradient id={`${id}-wood`} x2="100%" y2="100%">
                    <stop stopColor="#e5c59b" />
                    <stop offset=".58" stopColor="#d8b489" />
                    <stop offset="1" stopColor="#caa47b" />
                </linearGradient>
                <pattern id={`${id}-grain`} width="210" height="83" patternUnits="userSpaceOnUse">
                    <path d="M-35 13Q55 21 125 12T245 13 M-35 37Q35 31 117 38T245 37 M-35 64Q40 73 112 63T245 64" fill="none" stroke="#765635" strokeOpacity=".09" />
                </pattern>
                {STONE_COLORS.map(({ id: tone, light, shadow }) => (
                    <radialGradient key={tone} id={`${id}-${tone}`} cx="33%" cy="29%" r="76%">
                        <stop stopColor={light} />
                        <stop offset="1" stopColor={shadow} />
                    </radialGradient>
                ))}
            </defs>
            <rect width={viewSize} height={viewSize} rx="13" fill={`url(#${id}-wood)`} />
            <rect width={viewSize} height={viewSize} rx="13" fill={`url(#${id}-grain)`} />
            <g stroke="#5f4734" strokeWidth="1.2">
                {intersections.map((point) => <line key={`h-${point}`} x1={padding} x2={edge} y1={point} y2={point} />)}
                {intersections.map((point) => <line key={`v-${point}`} x1={point} x2={point} y1={padding} y2={edge} />)}
                <rect x={padding} y={padding} width={edge - padding} height={edge - padding} fill="none" />
            </g>
            <g fill="#5f4734">
                {starPoints.map(([row, col]) => (
                    <circle key={`${row}-${col}`} cx={intersections[col]} cy={intersections[row]} r="4" />
                ))}
            </g>
            {moves.map((stone) => (
                <Stone
                    key={cellIndex(stone.row, stone.col)}
                    id={id}
                    row={stone.row}
                    col={stone.col}
                    tone={getVisibleColor(stone, revealed)}
                    latest={stone === latest}
                />
            ))}
            {winningLines.map((line) => {
                const first = line[0];
                const last = line.at(-1);
                return (
                    <line
                        key={`${cellIndex(first.row, first.col)}-${cellIndex(last.row, last.col)}`}
                        x1={intersections[first.col]}
                        y1={intersections[first.row]}
                        x2={intersections[last.col]}
                        y2={intersections[last.row]}
                        className="omok-winning-line"
                        stroke="#ffe09a"
                        strokeWidth="4.5"
                        strokeLinecap="round"
                    />
                );
            })}
            {placement && <BoardTargets id={id} {...placement} />}
            {playing && (
                <circle className="omok-key-cursor" cx={intersections[col]} cy={intersections[row]} r="16.5" />
            )}
        </svg>
    );
}
