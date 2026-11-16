package com.islamsenegal.fatawa

import com.islamsenegal.fatawa.AnswerBlock.BulletList
import com.islamsenegal.fatawa.AnswerBlock.Heading
import com.islamsenegal.fatawa.AnswerBlock.NumberedList
import com.islamsenegal.fatawa.AnswerBlock.Paragraph
import com.islamsenegal.fatawa.AnswerBlock.Quote
import com.islamsenegal.fatawa.InlineStyle.Bold
import com.islamsenegal.fatawa.InlineStyle.Italic
import com.islamsenegal.fatawa.InlineStyle.Link
import com.islamsenegal.fatawa.InlineStyle.Strikethrough
import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerHtmlTest {
    private fun plain(text: String) = InlineText(text)

    @Test
    fun importerParagraphsKeepBoldAndLineBreaks() {
        // FatwaTextFormatter output: one div per paragraph, br inside, strong for emphasis.
        val html = "<div>Louange à Allah.</div><div><strong>Réponse :</strong><br>oui, c'est permis.</div><div><br></div>"

        assertEquals(
            listOf(
                Paragraph(plain("Louange à Allah.")),
                Paragraph(InlineText("Réponse :\noui, c'est permis.", listOf(InlineSpan(0, 9, Bold)))),
            ),
            AnswerHtml.blocks(html),
        )
    }

    @Test
    fun trixDoubleBreaksSeparateParagraphsInsideOneDiv() {
        val html = "<div>Premier paragraphe.<br><br>Second <em>paragraphe</em>.<br></div>"

        assertEquals(
            listOf(Paragraph(plain("Premier paragraphe.")), Paragraph(InlineText("Second paragraphe.", listOf(InlineSpan(7, 17, Italic))))),
            AnswerHtml.blocks(html),
        )
    }

    @Test
    fun trixListsQuotesAndHeadingsBecomeTheirOwnBlocks() {
        val html =
            "<h1>Les conditions</h1>" +
                "<ol><li>L'intention</li><li>La <strong>pureté</strong></li></ol>" +
                "<ul><li>Avant</li><li>Après<ul><li>Imbriqué</li></ul></li></ul>" +
                "<blockquote>Le Prophète a dit :<br>« Facilitez. »</blockquote>" +
                "<pre>texte brut</pre>"

        assertEquals(
            listOf(
                Heading(plain("Les conditions")),
                NumberedList(listOf(plain("L'intention"), InlineText("La pureté", listOf(InlineSpan(3, 9, Bold))))),
                BulletList(listOf(plain("Avant"), plain("Après"), plain("Imbriqué"))),
                Quote(plain("Le Prophète a dit :\n« Facilitez. »")),
                Paragraph(plain("texte brut")),
            ),
            AnswerHtml.blocks(html),
        )
    }

    @Test
    fun linksKeepTheirTargetAndEntitiesAreDecoded() {
        val html =
            """<div>Voir <a href="https://islamsenegal.com/f/3?a=1&amp;b=2" target="_blank">la fatwa</a> """ +
                """&amp; <del>l&#39;ancienne</del>&nbsp;version &lt;1&gt; &#x2014; &quot;fin&quot;.</div>"""

        assertEquals(
            listOf(
                Paragraph(
                    InlineText(
                        "Voir la fatwa & l'ancienne version <1> — \"fin\".",
                        listOf(InlineSpan(5, 13, Link("https://islamsenegal.com/f/3?a=1&b=2")), InlineSpan(16, 26, Strikethrough)),
                    ),
                ),
            ),
            AnswerHtml.blocks(html),
        )
    }

    @Test
    fun imageAttachmentsAreDroppedAndUnknownTagsKeepTheirText() {
        val html =
            """<div>Avant</div><figure data-trix-attachment="{&quot;url&quot;:&quot;x.jpg&quot;}" class="attachment">""" +
                """<img src="x.jpg"><figcaption class="attachment__caption">Légende</figcaption></figure>""" +
                """<div><span class="x">Après</span>  <font color="red">tout</font></div><p>&nbsp;</p>"""

        assertEquals(listOf(Paragraph(plain("Avant")), Paragraph(plain("Après tout"))), AnswerHtml.blocks(html))
    }

    @Test
    fun spacesAndNonBreakingSpacesAtTheEdgesOfABlockAreDropped() {
        val html = "<div>&nbsp;<strong> Cela repose</strong> sur ceci.&nbsp; </div><ol><li>&nbsp;Premier</li></ol>"

        assertEquals(
            listOf(
                Paragraph(InlineText("Cela repose sur ceci.", listOf(InlineSpan(0, 11, Bold)))),
                NumberedList(listOf(plain("Premier"))),
            ),
            AnswerHtml.blocks(html),
        )
    }

    @Test
    fun arabicPassagesSurviveUntouched() {
        val html = "<div>Allah dit :</div><div>إِنَّ مَعَ الْعُسْرِ يُسْرًا</div>"

        assertEquals(listOf(Paragraph(plain("Allah dit :")), Paragraph(plain("إِنَّ مَعَ الْعُسْرِ يُسْرًا"))), AnswerHtml.blocks(html))
    }

    @Test
    fun plainTextWithoutMarkupIsOneParagraph() {
        assertEquals(listOf(Paragraph(plain("Puis-je prier assis ?"))), AnswerHtml.blocks("Puis-je prier\n  assis ?"))
        assertEquals(emptyList(), AnswerHtml.blocks("  "))
    }
}
