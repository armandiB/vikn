// reLation, a score read from its file: RLScore.read. No server. The files are written here, small, in the
// shape HomewareSC's readers write (dcml_read.py, score_read.py).
TestRLScore : UnitTest {

	prFile { |text|
		var path = Platform.defaultTempDir +/+ "rl_score_test_%.json".format(UniqueID.next);
		File.use(path, "w") { |f| f.write(text) };
		^path
	}

	test_a_score_of_twelve_notes {
		// C, G above it, the E above that, then B flat: MIDI numbers and places on the line of fifths
		var path = this.prFile("{\"piece\":\"p\",\"source\":\"s\",\"duration\":4.0,\"global\":{\"name\":\"C\",\"tpc\":0,\"mode\":\"major\"},"
			++ "\"measures\":[[1,0.0,4.0,\"4/4\"]],\"notes\":[[0.0,1.0,60,0,1,1,1],[1.0,1.0,67,1,1,1,1],[2.0,1.0,76,4,1,1,1],[3.0,1.0,70,-2,1,1,1]],"
			++ "\"harmonies\":[],\"marks\":[]}");
		var score = RLScore.read(path);
		File.delete(path);
		this.assertEquals(score.system.steps, 12, "twelve steps to the octave when the file says no division");
		this.assertEquals(score.notes.collect(_[\pc]), [0, 7, 4, 10], "the pitch classes");
		this.assertEquals(score.notes.collect(_[\pitch]), [0, 7, 16, 10], "the pitches from middle C");
		this.assertEquals(score.info[\division], nil, "no division said");
		this.assertEquals(score.chords.size, 0, "a score nobody labelled has no chords");
	}

	test_a_score_in_another_division {
		// nineteen steps to the octave, a key a step: C (key 0), its fifth (11 steps), the major third an octave up
		// (6 + 19), and a B flat (two fifths down: 19 - 22 + 19 = 16)
		var text = "{\"piece\":\"p\",\"source\":\"s\",\"duration\":4.0,\"global\":{\"name\":\"C\",\"tpc\":0,\"mode\":\"major\"},"
			++ "\"division\":19,\"fifth\":11,\"reference\":0,"
			++ "\"measures\":[[1,0.0,4.0,\"4/4\"]],\"notes\":[[0.0,1.0,0,0,1,1,1],[1.0,1.0,11,1,1,1,1],[2.0,1.0,25,4,1,1,1],[3.0,1.0,16,-2,1,1,1]],"
			++ "\"harmonies\":[],\"marks\":[]}";
		var path = this.prFile(text), score = RLScore.read(path), sys = score.system;
		File.delete(path);
		this.assertEquals(sys.steps, 19, "the file's division is the system");
		this.assertEquals(score.notes.collect(_[\pitch]), [0, 11, 25, 16], "a key is a step: the pitch is the key from the reference");
		this.assertEquals(score.notes.collect(_[\pc]), [0, 11, 6, 16], "the pitch classes of nineteen");
		this.assert(score.notes.every { |n| sys.pc(n[\tpc] * sys.pitchInterval([3, 2])) == n[\pc] }, "each place on the line of fifths is that pitch class");
		this.assertEquals(score.info[\division], 19, "the division is kept");
		this.assertEquals(score.regions.system.steps, 19, "its regions are of that division");
		// a reference other than key 0
		path = this.prFile(text.replace("\"reference\":0", "\"reference\":19"));
		score = RLScore.read(path);
		File.delete(path);
		this.assertEquals(score.notes.collect(_[\pitch]), [-19, -8, 6, -3], "counted from the reference");
		this.assertEquals(score.notes.collect(_[\pc]), [0, 11, 6, 16], "the same pitch classes an octave lower");
		// what does not fit is refused
		path = this.prFile(text);
		this.assertException({ RLScore.read(path, RLEDO(12)) }, Error, "a system of another division is refused");
		File.delete(path);
		path = this.prFile(text.replace("\"fifth\":11", "\"fifth\":8"));
		this.assertException({ RLScore.read(path) }, Error, "and a file spelled on another fifth than the system's");
		File.delete(path);
	}

	test_a_division_with_several_circles_of_fifths {
		// fifteen steps: three circles of five fifths, no one line: the notes come without a place on it
		var path = this.prFile("{\"piece\":\"p\",\"source\":\"s\",\"duration\":2.0,\"global\":{\"name\":\"C\",\"tpc\":0,\"mode\":\"major\"},"
			++ "\"division\":15,\"fifth\":9,\"reference\":0,\"circle\":false,"
			++ "\"measures\":[[1,0.0,4.0,\"4/4\"]],\"notes\":[[0.0,1.0,2,null,1,1,1],[1.0,1.0,22,null,1,1,1]],\"harmonies\":[],\"marks\":[]}");
		var score = RLScore.read(path);
		File.delete(path);
		this.assertEquals(score.notes.collect(_[\pc]), [2, 7], "the pitch classes of fifteen");
		this.assertEquals(score.notes.collect(_[\tpc]), [nil, nil], "no place on a line of fifths");
	}
}
