package com.hamdiwanis.d2;

import com.hamdiwanis.d2.exec.D2Problem;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The error formats below are what d2 v0.8 prints. */
public class D2ProblemTest {

    @Test
    public void compileErrorFromStdin() {
        List<D2Problem> problems = D2Problem.parse("err: failed to compile -: -:5:1: connection missing destination\n");
        assertEquals(1, problems.size());
        assertNull(problems.get(0).file());
        assertEquals(5, problems.get(0).line());
        assertEquals(1, problems.get(0).column());
        assertEquals("connection missing destination", problems.get(0).message());
    }

    @Test
    public void validateError() {
        List<D2Problem> problems = D2Problem.parse("err: github.com/d2lang/d2/d2cli.validateCmd: 12:7: unknown shape \"circl\"");
        assertEquals(1, problems.size());
        assertNull(problems.get(0).file());
        assertEquals(12, problems.get(0).line());
        assertEquals(7, problems.get(0).column());
        assertEquals("unknown shape \"circl\"", problems.get(0).message());
    }

    @Test
    public void severalErrorsAndImportedFile() {
        List<D2Problem> problems = D2Problem.parse("""
                err: failed to compile -: -:1:1: first
                -:3:4: second
                other.d2:2:9: third
                """);
        assertEquals(3, problems.size());
        assertEquals("second", problems.get(1).message());
        assertEquals(3, problems.get(1).line());
        assertEquals("other.d2", problems.get(2).file());
    }

    @Test
    public void errorWithoutPosition() {
        List<D2Problem> problems = D2Problem.parse("err: failed to fetch icon: timeout\nsuccess: nothing\n");
        assertEquals(1, problems.size());
        assertEquals(0, problems.get(0).line());
        assertEquals("failed to fetch icon: timeout", problems.get(0).message());
    }
}
