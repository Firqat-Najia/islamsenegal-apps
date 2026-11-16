package com.islamsenegal.fatawa

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TextDirectionTest {
    @Test
    fun theFirstLetterDecidesTheDirection() {
        assertTrue(startsRightToLeft("إِنَّ مَعَ الْعُسْرِ يُسْرًا"))
        assertTrue(startsRightToLeft("« قال الله » puis le français"))
        assertFalse(startsRightToLeft("Allah dit : إِنَّ مَعَ الْعُسْرِ"))
        assertFalse(startsRightToLeft("1. Premier avis"))
        assertFalse(startsRightToLeft(""))
    }
}
