import { ArrowLeft, History, Info, ListChecks, Target } from 'lucide-react';
import { Link, Outlet, useOutletContext, useParams } from 'react-router';
import GameArtwork from '../components/GameArtwork';
import GameLaunch from '../components/GameLaunch';
import { games } from '../data/games';
import { getCategoryTone } from '../data/gameCategories';
import BlindOmokPage from './blind-omok/BlindOmokPage';
import './GamePages.css';
import RoomListPage from './RoomListPage';

const guideIcons = { instructions: ListChecks, victory: Target, hints: History };

function BackLink({ to, children }) {
    return (
        <Link className="ui-button game-back-link" to={to}>
            <ArrowLeft size={16} aria-hidden="true" />
            <span>{children}</span>
        </Link>
    );
}

function GameSteps({ items, placeholder }) {
    if (!items?.length) {
        return <p>{placeholder}</p>;
    }

    return (
        <ol>
            {items.map((item, index) => (
                <li key={index}>{item}</li>
            ))}
        </ol>
    );
}

function GameGuide({ sections, aiNote }) {
    return (
        <div className="game-guide">
            {sections.map(({ id, title, items, ordered }) => {
                const List = ordered ? 'ol' : 'ul';
                const Icon = guideIcons[id];

                return (
                    <section className="game-guide-section" data-guide={id} key={id ?? title}>
                        <h2>{Icon && <span className="game-guide-icon"><Icon size={19} aria-hidden="true" /></span>}{title}</h2>
                        <List role="list">
                            {items.map((item, index) => (
                                <li key={item}>
                                    {ordered && <span className="game-guide-step" aria-hidden="true">{index + 1}</span>}
                                    <span>{item}</span>
                                </li>
                            ))}
                        </List>
                    </section>
                );
            })}
            {aiNote && (
                <p className="game-guide-note">
                    <Info size={16} aria-hidden="true" />
                    <span><strong>AI 대전 안내</strong> {aiNote}</span>
                </p>
            )}
        </div>
    );
}

export function GameRoute() {
    const { gameId } = useParams();
    const game = games.find(({ id }) => id === gameId);

    return game ? <Outlet context={game} /> : <NotFoundPage missingGame />;
}

export function GameDetailPage() {
    const game = useOutletContext();

    return (
        <main className="page-content game-page game-detail-page" data-category={getCategoryTone(game.category)}>
            <BackLink to="/">게임 목록으로 돌아가기</BackLink>
            <article className="game-detail">
                <div className="game-detail-heading">
                    <div className="game-detail-intro">
                        <span className="category-tag">{game.category}</span>
                        <h1>{game.title}</h1>
                        {game.guide && <h2 className="game-detail-intro-title">게임 소개</h2>}
                        <p>{game.introduction || game.description}</p>
                        {game.features?.length > 0 && (
                            <ul className="game-feature-list" aria-label="게임 특징">
                                {game.features.map((feature) => <li key={feature}>{feature}</li>)}
                            </ul>
                        )}
                    </div>
                    <GameArtwork game={game} className="game-card-media game-detail-artwork" size={56} featured />
                </div>

                {game.guide ? (
                    <GameGuide sections={game.guide.sections} aiNote={game.guide.aiNote} />
                ) : (
                    <>
                        <section className="game-detail-section ui-card">
                            <h2>게임 규칙</h2>
                            <GameSteps items={game.rules} placeholder="상세 규칙 준비 중" />
                        </section>
                        {game.instructions?.length > 0 && (
                            <details className="game-detail-section ui-card">
                                <summary>자세한 게임 방법</summary>
                                <GameSteps items={game.instructions} placeholder="자세한 게임 방법 준비 중" />
                            </details>
                        )}
                    </>
                )}
            </article>
            <GameLaunch game={game} />
        </main>
    );
}

export function GameModePage({ mode }) {
    const game = useOutletContext();

    if (game.id === 'blind-omok'
        && mode.id === 'player'
        && game.availableModes?.includes('player')) {
        return (
            <RoomListPage
                game={game}
                backLink={
                    <BackLink to="..">
                        게임 상세로 돌아가기
                    </BackLink>
                }
            />
        );
    }

    if (game.id === 'blind-omok' && mode.id === 'ai') {
        return (
            <main className="page-content game-play-page">
                <BlindOmokPage
                    title={game.title}
                    modeTitle={mode.title}
                    rules={game.rules}
                    backLink={
                        <BackLink to="..">
                            게임 상세로 돌아가기
                        </BackLink>
                    }
                />
            </main>
        );
    }

    return (
        <main className="page-content game-page">
            <BackLink to="..">게임 상세로 돌아가기</BackLink>

            <section className="game-detail-section ui-card">
                <h1>{game.title}</h1>
                <p className="game-placeholder">
                    <mode.Icon size={19} aria-hidden="true" />
                    {mode.title}
                    <small className="game-mode-badge">준비 중</small>
                </p>
            </section>
        </main>
    );
}

export function NotFoundPage({ missingGame = false }) {
    return (
        <main className="page-content game-page">
            <BackLink to="/">게임 목록으로 돌아가기</BackLink>
            <section className="game-detail-section ui-card">
                <h1>{missingGame ? '게임을 찾을 수 없습니다.' : '페이지를 찾을 수 없습니다.'}</h1>
                <p>{missingGame ? '등록된 게임은 게임 목록에서 확인할 수 있습니다.' : '주소를 확인해 주세요.'}</p>
            </section>
        </main>
    );
}
