package moe.yumeyuka.yumehub.data.repository

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class DashboardFeedEventTest {
    private val repository =
        """{"id":"R_1","name":"rustyfiles","url":"https://github.com/o/rustyfiles",
            "owner":{"__typename":"User","id":"U_1","login":"o","avatarUrl":"https://a/o.png"}}"""

    private fun parse(json: String) =
        requireNotNull(dashboardFeedEvent(Json.parseToJsonElement(json).jsonObject))

    private val reactions =
        """"viewerCanReact":true,"reactionGroups":[
            {"content":"HEART","viewerHasReacted":false,"reactors":{"totalCount":2}},
            {"content":"EYES","viewerHasReacted":true,"reactors":{"totalCount":0}}]"""

    @Test
    fun releaseKeepsStructuredBodyAndReactions() {
        val html =
            "<h2><a href=\"https://github.com/o/r/releases\">2.12</a> (2026-12-17)</h2>" +
                "<h3>Features</h3><ul><li>Badge apps (<a href=\"https://github.com/o/r/c/1\">1</a>)</li></ul>"
        val event =
            parse(
                """{"__typename":"PublishedReleaseFeedItem","identifier":"1","createdAt":"2026-12-17T00:00:00Z",
                "release":{"id":"RE_1","url":"https://github.com/o/r/releases/tag/v2","name":"v2",
                "tagName":"v2","shortDescriptionHTML":${JsonPrimitive(html)},$reactions,
                "repository":$repository}}""",
            )
        val release = requireNotNull(event.payload.release)
        assertEquals("RE_1", release.id)
        assertEquals(html, release.bodyHtml)
        assertTrue(release.viewerCanReact)
        // 数量为 0 的分组不显示。
        assertEquals(listOf(GithubReactionContent.HEART), release.reactions.map { it.content })
        assertEquals(2, release.reactions.single().count)
    }

    @Test
    fun discussionCarriesCategoryAuthorAndCappedBody() {
        val blocks = (1..40).joinToString("") { "<p>${"x".repeat(300)}$it</p>" }
        val event =
            parse(
                """{"__typename":"CreatedDiscussionFeedItem","identifier":"2","createdAt":"2026-12-17T00:00:00Z",
                "discussion":{"id":"D_1","url":"https://github.com/o/r/discussions/3","title":"Hi",
                "author":{"__typename":"User","login":"g","avatarUrl":"https://a/g.png","name":"Özer"},
                "bodyText":"x","bodyHTML":${JsonPrimitive(blocks)},"number":3,
                "category":{"name":"Announcements","emojiHTML":"<div>📣</div>"},$reactions,
                "repository":$repository}}""",
            )
        val discussion = requireNotNull(event.payload.discussion)
        assertEquals("D_1", discussion.id)
        assertEquals("Announcements", discussion.category?.name)
        assertEquals("📣", discussion.category?.emoji)
        assertEquals("Özer", discussion.author?.name)
        // 只保留完整的前几个块，不在块中间截断。
        val html = requireNotNull(discussion.bodyHtml)
        assertTrue(html.length < blocks.length)
        assertTrue(html.startsWith("<p>") && html.endsWith("</p>"))
        assertEquals(html.split("<p>").size, html.split("</p>").size)
    }

    @Test
    fun missingReactionFieldsMeanNoReactions() {
        val event =
            parse(
                """{"__typename":"PublishedReleaseFeedItem","identifier":"3","createdAt":"2026-12-17T00:00:00Z",
                "release":{"id":"RE_2","url":"https://github.com/o/r/releases/tag/v3","name":"v3",
                "tagName":"v3","repository":$repository}}""",
            )
        val release = requireNotNull(event.payload.release)
        assertTrue(release.reactions.isEmpty())
        assertFalse(release.viewerCanReact)
        assertNull(release.bodyHtml)
    }
}
