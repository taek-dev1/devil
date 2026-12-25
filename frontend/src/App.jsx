import { useEffect, useLayoutEffect, useState } from 'react';
import { Search } from 'lucide-react';
import { Route, Routes, useLocation, useNavigationType } from 'react-router';
import './App.css';
import './game-categories.css';
import Header from './components/Header';
import GameCard from './components/GameCard';
import { games } from './data/games';
import { getCategoryTone } from './data/gameCategories';
import { playModes } from './data/playModes';
import { GameDetailPage, GameModePage, GameRoute, NotFoundPage } from './pages/GamePages';
import RoomDetailPage from './pages/RoomDetailPage';

function App() {
    const [user, setUser] = useState(null);

    // 로그인 회원 정보 조회
    useEffect(() => {
        if (!import.meta.env.DEV) return;

        const controller = new AbortController();

        fetch('/api/auth/me', {
            signal: controller.signal,
        })
            .then((response) => {
                if (!response.ok) {
                    throw new Error('회원 정보 조회 실패');
                }

                return response.json();
            })
            .then((data) => {
                setUser(data.authenticated ? data : null);
            })
            .catch((error) => {
                if (error.name !== 'AbortError') {
                    console.error(error);
                }
            });

        return () => controller.abort();
    }, []);

    // 구글 로그인
    const handleLogin = () => {
        const backendUrl = import.meta.env.VITE_BACKEND_URL;

        window.location.href =
            `${backendUrl}/oauth2/authorization/google`;
    };

    // 실제 로그아웃
    const handleLogout = async () => {
        try {
            const csrfResponse = await fetch('/api/auth/csrf', {
                redirect: 'error',
            });

            if (!csrfResponse.ok) {
                throw new Error('CSRF 토큰 조회 실패');
            }

            const csrf = await csrfResponse.json();

            const response = await fetch('/logout', {
                method: 'POST',
                headers: {
                    [csrf.headerName]: csrf.token,
                },
                redirect: 'error',
            });

            if (response.status !== 204) {
                throw new Error('로그아웃 실패');
            }

            setUser(null);
        } catch (error) {
            console.error(error);
            alert('로그아웃에 실패했습니다.');
        }
    };

    const { pathname } = useLocation();
    const navigationType = useNavigationType();

    useLayoutEffect(() => {
        if (navigationType !== 'POP') window.scrollTo(0, 0);
    }, [navigationType, pathname]);

    // 검색어 상태
    const [searchTerm, setSearchTerm] = useState('');

    // 선택한 카테고리 상태
    const [selectedCategory, setSelectedCategory] = useState('전체');

    // 게임 데이터에서 카테고리 목록 자동 생성
    const categories = [
        '전체',
        ...new Set(games.map((game) => game.category)),
    ];

    // 검색어와 선택한 카테고리에 맞는 게임 추출
    const filteredGames = games.filter((game) => {
        const keyword = searchTerm.trim().toLowerCase();

        const matchesSearch =
            game.title.toLowerCase().includes(keyword) ||
            game.description.toLowerCase().includes(keyword);

        const matchesCategory =
            selectedCategory === '전체' ||
            game.category === selectedCategory;

        return matchesSearch && matchesCategory;
    });

    const gameList = (
        <main className="page-content library-page" data-compact={games.length < 3}>
            <div className="library-head">
                <div className="library-intro">
                    <h1>게임 라이브러리</h1>
                    <p>기억력과 전략을 겨루는 게임을 만나보세요.</p>
                </div>
            </div>
            <div className="library-toolbar">
                <label className="game-search">
                    <Search size={19} aria-hidden="true" />
                    <input
                        type="search"
                        aria-label="게임 검색"
                        placeholder="게임 이름 검색"
                        value={searchTerm}
                        onChange={(event) => setSearchTerm(event.target.value)}
                    />
                </label>
                <div className="category-filters" role="group" aria-label="게임 카테고리">
                    {categories.map((category) => (
                        <button
                            key={category}
                            type="button"
                            className="ui-button category-filter"
                            data-category={getCategoryTone(category)}
                            aria-pressed={selectedCategory === category}
                            onClick={() => setSelectedCategory(category)}
                        >
                            {category}
                        </button>
                    ))}
                </div>
            </div>

            {/* 필터링된 게임 목록 */}
            <div className="game-grid">
                {filteredGames.map((game) => (
                    <GameCard key={game.id} game={game} />
                ))}
            </div>

            {/* 검색 결과가 없을 때 */}
            {filteredGames.length === 0 && (
                <p className="ui-card library-empty" role="status">검색 결과가 없습니다.</p>
            )}
        </main>
    );

    return (
        <>
            <Header
                user={user}
                onLogin={import.meta.env.DEV ? handleLogin : undefined}
                onLogout={handleLogout}
            />
            <Routes>
                <Route path="/" element={gameList} />

                <Route path="/games/:gameId" element={<GameRoute />}>
                    <Route index element={<GameDetailPage />} />

                    <Route
                        path="rooms/:roomId"
                        element={<RoomDetailPage />}
                    />

                    {playModes.map((mode) => (
                        <Route
                            key={mode.id}
                            path={mode.path}
                            element={<GameModePage mode={mode} />}
                        />
                    ))}
                </Route>

                <Route path="*" element={<NotFoundPage />} />
            </Routes>
        </>
    );
}

export default App;