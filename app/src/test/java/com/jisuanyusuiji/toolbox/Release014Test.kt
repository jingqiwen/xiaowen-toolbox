package com.jisuanyusuiji.toolbox

import com.jisuanyusuiji.toolbox.data.ToolRegistry
import com.jisuanyusuiji.toolbox.tools.calc.*
import com.jisuanyusuiji.toolbox.tools.extra.*
import com.jisuanyusuiji.toolbox.tools.graph.*
import com.jisuanyusuiji.toolbox.tools.lab.*
import com.jisuanyusuiji.toolbox.tools.random.drawNumbers
import com.jisuanyusuiji.toolbox.tools.probability.discreteProbability
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class Release014Test {
    private fun near(expected: Double, actual: Double) = assertEquals(expected, actual, 1e-8)
    @Test fun registry() {
        assertEquals(98, ToolRegistry.all.size)
        assertEquals(98, ToolRegistry.all.distinctBy { it.id }.size)
        assertTrue(ToolRegistry.all.all { it.name.isNotBlank() && it.desc.isNotBlank() })
    }
    @Test fun precedence() {
        mapOf("-2²" to -4.0, "(-2)^2" to 4.0, "2^-3" to .125, "2^3^2" to 512.0, "-3!" to -6.0,
            "2（3+4）" to 14.0, "π(2)" to 2*Math.PI, "root(-8,3)" to -2.0).forEach { (input, expected) ->
            near(expected, CalcExpr.evaluate(input).value!!)
        }
    }
    @Test fun combinations() {
        near(10.0, CalcExpr.evaluate("ncr(5,2)").value!!)
        near(20.0, CalcExpr.evaluate("npr(5,2)").value!!)
        near(1.0, CalcExpr.evaluate("ncr(1000000000,1000000000)").value!!)
        for (s in listOf("ncr(5,2.5)", "npr(9,10)","sqrt(-1)", "acos(2)", "1/0", "exp(1000)", "2".repeat(513)))
            assertFalse(CalcExpr.evaluate(s).ok)
    }
    @Test fun angleModes() {
        near(1.0, CalcExpr.evaluate("sin(90)",true).value!!)
        near(1.0, CalcExpr.evaluate("sin(100)",grads=true).value!!)
        near(1.0, CalcExpr.evaluate("sin(pi/2)").value!!)
        assertFalse(CalcExpr.evaluate("tan(90)",true).ok)
    }
    @Test fun display() {
        assertEquals("1/3",displayNumber(1.0/3,"分数",4))
        assertEquals("12° 30′ 0″",displayNumber(12.5,"度分秒",4))
        assertEquals("1.25 × 10^-6",displayNumber(0.00000125,"Eng",4))
        assertEquals("1.23", displayNumber(1.2345,"Fix",2))
        assertEquals("0.3",prettyNumber(.1+.2))
    }
    @Test fun graph() {
        fun parse(s: String) = GraphParser(s) { if (it == "x") 3.0 else null }.parse()
        near(-9.0,parse("-x^2"))
        near(6.0,parse("x(x-1)"))
        near(3.0,parse("log2(8)"))
        near(Math.PI/4,parse("atan2(1,1)"))
        assertTrue(runCatching { parse("pow(1)") }.isFailure)
        assertFalse(validAxis(1.0,1.0+1e-13))
        assertFalse(validAxis(0.0,Double.POSITIVE_INFINITY))
    }
    @Test fun quartic() {
        val p = Polynomial(listOf(1.0,0.0,-5.0,0.0,4.0))
        assertArrayEquals(doubleArrayOf(-2.0,-1.0,1.0,2.0),p.roots().toDoubleArray(),1e-9)
        assertEquals("(−∞, -2) ∪ (-1, 1) ∪ (2, +∞)",p.inequality(">"))
    }
    @Test fun repeatedRoots() {
        val p = Polynomial(listOf(1.0,-4.0,6.0,-4.0,1.0))
        assertEquals("{1}",p.inequality("≤"))
        assertEquals("∅",p.inequality("<"))
        assertTrue(Polynomial(listOf(1.0,0.0,1.0)).roots().isEmpty())
        near(0.0,Polynomial(listOf(1.0,0.0,0.0)).roots().single())
    }
    @Test fun solver() {
        near(0.7390851332,solveInterval("cos(x)=x",0.0,1.0))
        assertTrue(runCatching { solveInterval("1/x",-1.0,1.0) }.isFailure)
        assertTrue(runCatching { solveInterval("tan(x)",1.0,2.0) }.isFailure)
    }
    @Test fun bits() {
        assertTrue(bitResult("FF","0F",16,"AND").startsWith("DEC   15\n"))
        assertTrue(bitResult("0","",10,"NOT").contains("FFFFFFFF"))
        assertTrue(bitResult("1010","1100",2,"XOR").startsWith("DEC   6\n"))
    }
    @Test fun complex() {
        assertTrue(complexReport("3+4i").contains("模  5\n"))
        assertTrue(complexReport("3+4i").contains("共轭  3-4i"))
    }
    @Test fun units() {
        assertEquals("1024 MiB",quickConversion("1GiB转MiB"))
        assertEquals("1000 MB",quickConversion("1 GB to MB"))
        assertEquals("1.524 m",quickConversion("5英尺转米"))
        assertEquals("0 °C",quickConversion("32°F转°C"))
        assertNull(quickConversion("-1K转°C"))
        assertEquals("3.785411784 L",quickConversion("1gal转L"))
        assertEquals("8 bit",quickConversion("1B转bit"))
        assertNotEquals("0 J",quickConversion("1eV转J"))
    }
    @Test fun roundTrips() {
        for (cat in UNIT_CATEGORIES) for (u in cat.units) {
            val base = cat.units.first()
            near(25.0,convertUnit(cat,base,u,convertUnit(cat,u,base,25.0)))
        }
    }
    @Test fun uniqueSampling() {
        for (i in 0..50) {
            val sample = drawNumbers("-0.02","0.02",2,5,false,Random(i))
            assertEquals(setOf("-0.02","-0.01","0.00","0.01","0.02"),sample.toSet())
        }
        assertEquals(listOf("1"),drawNumbers("1","1",0,1,false))
        assertEquals(100,drawNumbers(Long.MIN_VALUE.toString(),Long.MAX_VALUE.toString(),0,100,false).distinct().size)
        assertTrue(runCatching { drawNumbers("0","0.01",2,3,false) }.isFailure)
    }
    @Test fun fuel() {
        near(8.0,fuelPer100(500.0,40.0)!!)
        assertNull(fuelPer100(0.0,20.0))
    }
    @Test fun bill() {
        assertEquals(listOf(34L,33L,33L),splitBill("1",3,"0"))
        for (i in 1..500) assertEquals(1100L,splitBill("10",i,"10").sum())
        assertTrue(runCatching { splitBill("100",Int.MAX_VALUE,"0") }.isFailure)
    }
    @Test fun mediaBounds() {
        assertEquals(1 to 4096,imageTarget(2,30000,4096))
        assertEquals(4000 to 4000,imageTarget(12000,12000,12000))
    }
    @Test fun probability() {
        near(.375,discreteProbability(4,.5,2).first)
        near(.6875,discreteProbability(4,.5,2).second)
        near(.01261461135,discreteProbability(null,1000.0,1000).first)
        near(.017839011,discreteProbability(2000,.5,1000).first)
        near(1.0,discreteProbability(1,1.0,1).second)
    }
    @Test fun household() {
        assertTrue(evaluateProject("price",listOf("12","300","11","200")).contains("A 更划算"))
        assertTrue(evaluateProject("sale",listOf("100","8","5","90")).contains("¥76.00"))
        assertTrue(evaluateProject("electricity",listOf("1000","2","0.5","30")).contains("¥30.00"))
        assertTrue(evaluateProject("battery",listOf("10000","5","10","80")).contains("4.00 小时"))
    }
    @Test fun circuits() {
        for (a in listOf("5||1000|","|0.005||0.025","||1000|0.025","5|0.005||","5|||0.025","|0.005|1000|"))
            assertEquals("U   5 V\nI   0.005 A\nR   1000 Ω\nP   0.025 W",evaluateProject("ohm",a.split("|")))
        assertTrue(evaluateProject("parallel",listOf("100,100")).contains("50 Ω"))
        assertTrue(evaluateProject("rc",listOf("1","1","5")).contains("0.001 s"))
    }
    @Test fun travelAndCamera() {
        assertTrue(evaluateProject("distance",listOf("0","0","0","1")).contains("111.20 km"))
        assertTrue(evaluateProject("exposure",listOf("2.8","1/125","100","5.6","400")).contains("0.008 s"))
        assertTrue(evaluateProject("print_size",listOf("300","600","300")).contains("2.54 × 5.08"))
    }
    @Test fun text() {
        assertEquals("1. A\n2. B", cleanLines(" B\nA \nB\n",true,true,true,true))
    }
    @Test fun bins() {
        assertEquals(listOf(2,3),histogram(listOf(0.0,1.0,2.0,3.0,4.0),2))
        assertEquals(listOf(2), histogram(listOf(1.0,1.0),5))
    }
    @Test fun stopwatch() { assertEquals("01:01:01.23",elapsed(3661234)) }
}
