const categoryTones = new Map([
    ['전략', 'strategy'],
    ['심리', 'psychology'],
    ['기억력', 'memory'],
    ['추리', 'deduction'],
    ['수리', 'math'],
    ['논리', 'logic'],
    ['순발력', 'reflex'],
]);

export function getCategoryTone(category) {
    return categoryTones.get(category?.replace(/ 게임$/, '')) ?? 'neutral';
}
