package com.reelblock.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Creating content is never blocked: the camera, the gallery picker and
 * the editor for a post, story or reel. Field bug (Instagram 458, Galaxy
 * S24): picking a video for a story opened the story editor, whose Music,
 * Mute and "Share to" icons over the video preview read as a reel, and
 * the user was sent back out of Instagram again and again.
 */
class CreationFlowTest {

    @Test
    fun `story editor with a video is not a reel`() {
        assertThat(ReelDetector.detectScreen(NodeSnapshotFactory.ig458StoryEditorScreen()))
            .isEqualTo(ScreenType.OTHER)
    }

    @Test
    fun `the same icons and video without creation ids still read as a reel`() {
        // Control: the fixture really trips the fuzzy reel check, and that
        // check is untouched for screens outside the creation flow.
        assertThat(ReelDetector.detectScreen(NodeSnapshotFactory.ig458StoryEditorWithoutCreationIds()))
            .isEqualTo(ScreenType.REEL_VIEWER)
    }

    @Test
    fun `camera is not blocked in any mode`() {
        for (mode in listOf("POST", "STORY", "INSTANTS", "REEL")) {
            assertThat(ReelDetector.detectScreen(NodeSnapshotFactory.ig458CameraScreen(mode)))
                .isEqualTo(ScreenType.OTHER)
        }
    }

    @Test
    fun `gallery picker with videos is not blocked`() {
        assertThat(ReelDetector.detectScreen(NodeSnapshotFactory.ig458GalleryScreen()))
            .isEqualTo(ScreenType.OTHER)
    }

    @Test
    fun `creation screens never read as a dm thread`() {
        listOf(
            NodeSnapshotFactory.ig458CameraScreen(),
            NodeSnapshotFactory.ig458GalleryScreen(),
            NodeSnapshotFactory.ig458StoryEditorScreen(),
        ).forEach { screen ->
            assertThat(ReelDetector.detectScreen(screen)).isNotEqualTo(ScreenType.DM_THREAD)
        }
    }

    @Test
    fun `the reel player's own ids still win over creation ids`() {
        val both = NodeSnapshotFactory.node(
            id = "com.instagram.android:id/root",
            children = listOf(
                NodeSnapshotFactory.ig458CameraScreen(),
                NodeSnapshotFactory.node(id = "com.instagram.android:id/clips_viewer_view_pager"),
            ),
        )
        assertThat(ReelDetector.detectScreen(both)).isEqualTo(ScreenType.REEL_VIEWER)
    }

    @Test
    fun `posting a story from home is never blocked`() {
        val sm = SessionStateMachine()
        val path = listOf(
            NodeSnapshotFactory.homeFeedScreen(),
            NodeSnapshotFactory.ig458CameraScreen(),
            NodeSnapshotFactory.ig458GalleryScreen(),
            NodeSnapshotFactory.ig458StoryEditorScreen(),
            NodeSnapshotFactory.ig458StoryEditorScreen(),
        )
        for (screen in path) {
            val action = sm.handleScreen(
                ReelDetector.detectScreen(screen),
                ReelDetector.extractReelSignature(screen),
            )
            assertThat(action).isNotEqualTo(SessionStateMachine.Action.BLOCK_REEL)
        }
    }

    @Test
    fun `creation flow leaves no dm context - a reel after it is still blocked`() {
        val sm = SessionStateMachine()
        fun step(s: NodeSnapshot) = sm.handleScreen(ReelDetector.detectScreen(s), ReelDetector.extractReelSignature(s))
        step(NodeSnapshotFactory.homeFeedScreen())
        sm.noteStableNonDmSurface()
        step(NodeSnapshotFactory.ig458StoryEditorScreen())
        assertThat(step(NodeSnapshotFactory.dmLaunchedReelScreen("alice")))
            .isEqualTo(SessionStateMachine.Action.BLOCK_REEL)
    }

    @Test
    fun `reels tab is still blocked after using the camera`() {
        val sm = SessionStateMachine()
        fun step(s: NodeSnapshot) = sm.handleScreen(ReelDetector.detectScreen(s), ReelDetector.extractReelSignature(s))
        step(NodeSnapshotFactory.ig458StoryEditorScreen())
        assertThat(step(NodeSnapshotFactory.reelsTabScreen()))
            .isEqualTo(SessionStateMachine.Action.BLOCK_REEL)
    }
}
