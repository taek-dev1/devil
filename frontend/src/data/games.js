
import { Grid3X3, Hash } from 'lucide-react';
import blindOmokCover from '../assets/blind-omok-cover.svg';

export const games = [
    {
        id: 'blind-omok',
        title: '블라인드 오목',
        description: '색에 가려진 흑백을 기억하며 두는 전략 오목 게임',
        category: '전략 게임',
        image: blindOmokCover,
        imageAlt: '나무 오목판의 일부에 흑백과 다섯 가지 색의 돌이 놓인 모습',
        icon: Grid3X3,
        availableModes: [
            'ai',
            ...(import.meta.env.DEV ? ['player'] : []),
        ],
        features: ['15×15 오목판', 'AI 난이도 3단계', '착수 복기'],
        introduction: '돌의 색상만으로는 내 돌과 상대의 돌을 구분할 수 없는 기억력 전략 게임입니다.',
        rules: [
            '돌의 진영은 가려집니다. 내 돌과 상대 돌이 놓인 위치를 기억하세요.',
            '실제 흑백 기준으로 한 방향에 정확히 5목 또는 6목을 연결하면 승리합니다.',
            '7목 이상도 둘 수 있지만 승리로 인정되지 않으며, 33·44 금수는 없습니다.',
            '판이 가득 찰 때까지 승자가 없으면 무승부입니다.',
        ],
        guide: {
            sections: [
                {
                    id: 'instructions',
                    title: '게임 방법',
                    ordered: true,
                    items: [
                        '돌을 놓을 때마다 이번 게임에서 사용할 수 있는 색 중 원하는 색상을 선택할 수 있습니다.',
                        '플레이 중에는 돌이 선택한 색상으로 표시되고, 실제 흑백은 가려집니다.',
                        '자신과 상대방이 놓은 돌의 위치를 기억하며 오목을 완성해야 합니다.',
                    ],
                },
                {
                    id: 'victory',
                    title: '승리 조건',
                    items: [
                        '가로, 세로, 대각선 중 한 방향으로 자신의 돌을 정확히 5개 또는 6개 연속으로 연결하면 승리합니다.',
                        '7목 이상도 둘 수 있지만 승리로 인정되지 않으며, 33·44 금수는 없습니다.',
                        '오목판이 가득 찰 때까지 승자가 없으면 무승부입니다.',
                    ],
                },
                {
                    id: 'hints',
                    title: '힌트 및 복기',
                    items: [
                        '힌트는 자신의 차례에 한 게임당 2회 사용할 수 있으며, 5초 동안 모든 돌의 실제 흑백이 공개됩니다.',
                        '게임 종료 후 실제 흑백이 공개되며, 돌을 놓은 순서대로 복기할 수 있습니다.',
                    ],
                },
            ],
            aiNote: 'AI는 사용자가 직전에 놓은 돌과 동일한 색상으로 돌을 놓습니다. AI의 선공 첫 돌은 검정색으로 표시됩니다.',
        },
    },
    {
        id: 'number-game',
        title: '숫자 게임',
        description: '숫자를 활용한 심리 전략 게임',
        category: '심리 게임',
        image: null,
        icon: Hash,
        artworkTone: 'violet',
        availableModes: [],
        rules: [],
        instructions: [],
    },
];
