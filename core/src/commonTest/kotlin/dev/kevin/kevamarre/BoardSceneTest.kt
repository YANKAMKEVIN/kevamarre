package dev.kevin.kevamarre

import dev.kevin.kevamarre.domain.model.Move
import dev.kevin.kevamarre.domain.model.Point
import dev.kevin.kevamarre.domain.rules.Rules
import dev.kevin.kevamarre.domain.scene.BoardScene
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardSceneTest {
    private val cross = Fixtures.board(Fixtures.cross)
    private val bollards = Fixtures.cross.bollards

    @Test
    fun `au repos chaque cordage est tendu entre ses deux bittes dans l ordre de la pile`() {
        val frame = BoardScene(cross).frame(0)
        assertEquals(listOf(0, 1), frame.ropes.map { it.rope })
        assertEquals(bollards[0], frame.ropes[0].a)
        assertEquals(bollards[3], frame.ropes[0].b)
        assertTrue(frame.pops.isEmpty())
        assertNull(frame.shaken)
        assertTrue(frame.ropes.all { it.alpha == 1f && it.flash == 0f && it.held == -1 })
    }

    @Test
    fun `le bout tenu suit le doigt et passe au dessus`() {
        val board = Fixtures.board(Fixtures.three)
        val scene = BoardScene(board)
        scene.hold(0, 1, Point(40.0, 40.0))
        assertTrue(scene.isHeld)
        val frame = scene.frame(0)
        assertEquals(0, frame.ropes.last().rope)
        assertEquals(Point(40.0, 40.0), frame.ropes.last().b)
        assertEquals(1, frame.ropes.last().held)
        scene.hold(0, 0, Point(1.0, 2.0))
        assertEquals(
            Point(1.0, 2.0),
            scene
                .frame(0)
                .ropes
                .last()
                .a,
        )
        scene.release()
        assertFalse(scene.isHeld)
        assertEquals(listOf(0, 1, 2), scene.frame(0).ropes.map { it.rope })
    }

    @Test
    fun `un geste joue glisse puis les cordages liberes se retirent l un apres l autre`() {
        val scene = BoardScene(cross)
        val move = Move.Shift(1, 0, 4)
        val result = Rules.apply(cross, move)!!
        scene.hold(1, 0, Point(60.0, 100.0))
        scene.play(cross, move, result.freed, result.board, now = 1000)
        assertFalse(scene.isHeld)
        assertTrue(scene.isBusy(1000))
        // Départ : le bout part de là où le doigt l'a lâché.
        assertEquals(
            Point(60.0, 100.0),
            scene
                .frame(1000)
                .ropes
                .first { it.rope == 1 }
                .a,
        )
        // Fin du glissement : il est sur sa bitte, rien n'a encore disparu.
        val moved = scene.frame(1000 + BoardScene.FREE_DELAY_MS)
        assertEquals(2, moved.ropes.size)
        assertEquals(
            bollards[4].x,
            moved.ropes
                .first { it.rope == 1 }
                .a.x,
            1.5,
        )
        // Le premier cordage se rétracte : il pâlit et deux éclats s'ouvrent à ses bouts.
        val leaving = scene.frame(1000 + BoardScene.FREE_DELAY_MS + BoardScene.FREE_MS / 2)
        val first = leaving.ropes.first { it.rope == 0 }
        assertTrue(first.alpha < 1f)
        assertEquals(2, leaving.pops.count { it.rope == 0 })
        assertTrue(leaving.pops.all { it.progress in 0f..1f })
        // Le second part plus tard.
        val late = scene.frame(1000 + BoardScene.FREE_DELAY_MS + BoardScene.FREE_MS + 20)
        assertEquals(listOf(1), late.ropes.map { it.rope })
        val end = 1000 + BoardScene.FREE_DELAY_MS + BoardScene.FREE_STAGGER_MS + BoardScene.FREE_MS
        assertFalse(scene.isBusy(end))
        assertTrue(scene.frame(end).ropes.isEmpty())
    }

    @Test
    fun `sans prise prealable le bout part de sa bitte et un geste sans liberation dure peu`() {
        val board = Fixtures.board(Fixtures.three)
        val scene = BoardScene(board)
        val move = Move.Shift(2, 1, 6)
        val result = Rules.apply(board, move)!!
        scene.play(board, move, result.freed, result.board, now = 0)
        assertEquals(
            Fixtures.three.bollards[5],
            scene
                .frame(0)
                .ropes
                .last()
                .b,
        )
        assertTrue(scene.isBusy(BoardScene.MOVE_MS - 1))
        assertFalse(scene.isBusy(BoardScene.MOVE_MS))
        assertEquals(
            Fixtures.three.bollards[6],
            scene
                .frame(BoardScene.MOVE_MS)
                .ropes
                .last()
                .b,
        )
        assertEquals(result.board, scene.board)
    }

    @Test
    fun `un cabestan tourne avec ses cordages sous le doigt puis jusqu a son cran`() {
        val board = Fixtures.board(Fixtures.capstan)
        val scene = BoardScene(board)
        scene.twist(0, PI / 3)
        val twisted = scene.frame(0)
        assertEquals(listOf(PI / 3), twisted.capstanAngles)
        // Le bout sur le cabestan a bougé, celui du quai non.
        assertEquals(Fixtures.capstan.bollards[0], twisted.ropes.first { it.rope == 0 }.a)
        assertTrue(twisted.ropes.first { it.rope == 0 }.b != Fixtures.capstan.bollards[4])
        val move = Move.Turn(0, 1)
        val result = Rules.apply(board, move)!!
        scene.play(board, move, result.freed, result.board, now = 0)
        val mid = scene.frame(BoardScene.MOVE_MS / 2)
        assertTrue(mid.capstanAngles[0] > PI / 3)
        assertEquals(0.0, scene.frame(BoardScene.MOVE_MS + 1).capstanAngles[0])
    }

    @Test
    fun `un tour lache a rebours rejoint son cran par le plus court chemin`() {
        val board = Fixtures.board(Fixtures.capstan)
        val scene = BoardScene(board)
        scene.twist(0, -2 * PI / 3 + 0.1)
        val move = Move.Turn(0, 2)
        val result = Rules.apply(board, move)!!
        scene.play(board, move, result.freed, result.board, now = 0)
        // Deux crans dans le sens horaire valent un cran à rebours : le plateau ne fait pas le grand tour.
        val start = scene.frame(0).capstanAngles[0]
        assertEquals(4 * PI / 3 + 0.1, start, 1e-6)
    }

    @Test
    fun `un refus fait clignoter les cordages genants et trembler la bitte`() {
        val scene = BoardScene(cross)
        scene.refuse(listOf(1), 2, now = 500)
        assertTrue(scene.isBusy(500))
        val frame = scene.frame(500 + BoardScene.REFUSE_MS / 12)
        assertTrue(frame.ropes.first { it.rope == 1 }.flash > 0f)
        assertEquals(0f, frame.ropes.first { it.rope == 0 }.flash)
        assertEquals(2, frame.shaken)
        assertTrue(frame.shake != 0.0)
        assertFalse(scene.isBusy(500 + BoardScene.REFUSE_MS))
        assertNull(scene.frame(500 + BoardScene.REFUSE_MS).shaken)
    }

    @Test
    fun `recaler efface tout`() {
        val scene = BoardScene(cross)
        scene.hold(1, 0, Point(1.0, 1.0))
        scene.refuse(listOf(0), null, 0)
        val other = Fixtures.board(Fixtures.three)
        scene.reset(other)
        assertFalse(scene.isHeld)
        assertFalse(scene.isBusy(1))
        assertEquals(other, scene.board)
        assertEquals(3, scene.frame(1).ropes.size)
    }

    @Test
    fun `l arrivee depasse un peu puis se pose`() {
        assertEquals(0.0, BoardScene.easeOut(0.0), 1e-9)
        assertEquals(1.0, BoardScene.easeOut(1.0), 1e-9)
        assertTrue(BoardScene.easeOut(0.8) > 1.0)
        assertEquals(Point(5.0, 10.0), BoardScene.lerp(Point(0.0, 0.0), Point(10.0, 20.0), 0.5))
    }
}
