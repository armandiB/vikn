// reLation, reading a piece: RLScore and RLFit, on progressions whose reading is known. No server. The costs are
// the hand-set model's; a counted model is checked in HomewareSC (Math/Category_Theory/fit) on a corpus.
TestRLFit : UnitTest {

	prTriads { ^RLScale.major(RLEDO(12)).triads }
	prIn { |scale, degrees| ^RLFit.events(degrees.collect { |d| scale.triads.chord(d) }, scale) }

	test_periods_of_a_word {
		this.assertEquals(RLFit.periods([3, 3, 3, 3]).collect { |p| [p[\start], p[\period], p[\length]] }, [[0, 1, 4]], "one step repeated");
		this.assertEquals(RLFit.periods([5, 3, 5, 3, 5, 3, 1]).collect { |p| [p[\start], p[\unit], p[\repeats]] }, [[0, [5, 3], 3]], "a unit of two, three times; not its double");
		this.assertEquals(RLFit.periods([1, 3, 3]), [], "two equal steps are not yet a pattern");
		this.assertEquals(RLFit.periods([0, 0, 0, 0]), [], "a root that stays is none");
		this.assertEquals(RLFit.periods([3, 3, nil, 3, 3]), [], "an unknown step breaks a run");
		this.assertEquals(RLFit.periods([\P, \L, \P, \L]).collect { |p| p[\unit] }, [[\P, \L]], "words of any kind");
	}

	test_a_ring_of_fifths_in_one_key {
		var c = RLScale.major(RLEDO(12)), fit = RLFit(this.prIn(c, [0, 3, 6, 2, 5, 1, 4, 0]), RLRegions(RLEDO(12)));
		var seg = fit.segments.first;
		this.assertEquals(fit.segments.size, 1, "one passage");
		this.assertEquals([seg[\kind], seg[\region], seg[\name]], [\region, [0, \major], \T], "in C major, the tonic region");
		this.assertEquals(seg[\numerals], ["I", "IV", "viio", "iii", "vi", "ii", "V", "I"], "its chords as Roman numerals");
		this.assertEquals(seg[\word], 3 ! 7, "the roots a fourth up, seven times");
		this.assertEquals(seg[\progressions], \ascending ! 7, "ascending progressions");
		this.assertEquals(seg[\patterns].collect { |p| [p[\unit], p[\repeats]] }, [[[3], 7]], "found as one pattern");
		this.assertEquals(fit.surprises, [], "nothing stands out");
		this.assertFloatEquals(fit.segments.sum { |s| s[\cost] }, fit.cost, "the passages' costs add up to the fit's");
	}

	test_a_broken_pattern_is_a_surprise {
		var c = RLScale.major(RLEDO(12)), fit = RLFit(this.prIn(c, [0, 3, 6, 2, 5, 1, 3, 4, 0]), RLRegions(RLEDO(12)));
		var s = fit.surprises.first;
		this.assertEquals(fit.surprises.size, 1, "one surprise");
		this.assertEquals([s[\kind], s[\at], s[\expected], s[\actual], s[\by]], [\break, 6, "V", "IV", -1], "after ii the ring asks for V: IV came, one step under");
	}

	test_two_keys {
		var edo = RLEDO(12), c = RLScale.major(edo), g = RLScale.major(edo, 7);
		var fit = RLFit(this.prIn(c, [0, 3, 4, 0, 5, 1, 4, 0]) ++ this.prIn(g, [4, 0, 3, 4, 0, 1, 4, 0]), RLRegions(edo));
		this.assertEquals(fit.segments.collect { |s| [s[\first], s[\last], s[\name]] }, [[0, 7, \T], [8, 15, \D]], "C major, then its dominant region, cut where it was made");
		this.assertEquals(fit.segments[1][\numerals], ["V", "I", "IV", "V", "I", "ii", "V", "I"], "the second passage read in G major");
		this.assertFloatEquals(fit.segments.sum { |s| s[\cost] }, fit.cost, "the passages' costs add up, the change of region counted");
	}

	test_a_chord_written_again_goes_on {
		// a model in which a dominant follows itself more cheaply than a tonic does, as the counts on analysts'
		// labels have it (V, V7): every label a step, a piece that sits on its tonic chord is cheaper as a dominant
		var edo = RLEDO(12), c = RLScale.major(edo), model = RLFit.handModel, plain, again, once;
		var piece = this.prIn(c, [0, 0, 0, 0, 0, 0, 4, 0, 0, 0]);
		model[\major][\step][4][4] = 0;
		model[\major][\step][0][0] = 1.5;
		plain = RLFit(piece, RLRegions(edo), model);
		this.assertEquals(plain.segments.collect { |s| s[\name] }, [\SD], "every label a step: C C C C C C G C C C reads in F major, a fifth below");
		model[\again] = 0;
		again = RLFit(piece, RLRegions(edo), model);
		this.assertEquals(again.segments.collect { |s| s[\name] }, [\T], "a chord written again going on: in C major");
		once = RLFit(this.prIn(c, [0, 4, 0]), RLRegions(edo), model);
		this.assertFloatEquals(again.cost, once.cost, "at the cost of C G C, each written once");
		this.assertEquals(RLFit.handModel[\again], nil, "the hand-set model prices every label, unless asked");
		this.assertEquals(RLFit.handModel((again: 0))[\again], 0, "asked");
	}

	test_the_fit_as_data {
		var edo = RLEDO(12), c = RLScale.major(edo), g = RLScale.major(edo, 7);
		var fit = RLFit(this.prIn(c, [0, 3, 4, 0, 5, 1, 4, 0]) ++ this.prIn(g, [4, 0, 3, 4, 0, 1, 4, 0]), RLRegions(edo));
		var d = fit.data, ch = d[\chords];
		this.assertEquals(ch.collect { |x| x[\passage] }, (0 ! 8) ++ (1 ! 8), "each chord in its passage");
		this.assertEquals(ch.collect { |x| x[\numeral] }, fit.segments[0][\numerals] ++ fit.segments[1][\numerals], "its numeral there");
		this.assertEquals(ch.collect { |x| x[\move] }.copyRange(0, 3), [nil, "ascending", "superstrong", "ascending"], "the step into it; none into the first");
		this.assertFloatEquals(ch.sum { |x| x[\step] + x[\change] }, fit.cost, "the chords' costs and the changes' add up to the fit's");
		this.assertEquals(d[\states][ch[8][\state]][\title], "G major (D)", "the context of the second passage, by name");
		this.assertEquals(d[\states][ch[8][\state]][\tones], g.degrees, "and its scale's tones");
		this.assertEquals(d[\passages].collect { |p| [p[\first], p[\last], p[\state]] }, [[0, 7, ch[0][\state]], [8, 15, ch[8][\state]]], "the passages");
		this.assertEquals(d[\chart][\major].detect { |row| row[0] == "D" }, ["D", 1, "major", 1], "Schoenberg's chart goes with it");
	}

	test_choosing_between_chords_the_notes_price_alike {
		// C F G C, then B D F, then C: the diminished triad could be the dominant seventh it is the top of
		var edo = RLEDO(12), c = RLScale.major(edo), regions = RLRegions(edo);
		var list = { |extra|
			var chords = RLFit.events([0, 3, 4, 0, 6, 0].collect { |d| c.triads.chord(d) }, c);
			chords[4][\alternatives] = [(pcs: [7, 11, 2, 5], root: 7, onset: chords[4][\onset], dur: 1, label: "G7", extra: extra)];
			chords
		};
		var plain = RLFit(list.(0.2), regions), cheap = RLFit.choosing(list.(0.2), regions), dear = RLFit.choosing(list.(5), regions);
		this.assertEquals(cheap.chosen, [0, 0, 0, 0, 1, 0], "the passage takes the dominant seventh: V7 to I is worth more than the notes lose");
		this.assertEquals(cheap.segments.first[\numerals], ["I", "IV", "V", "I", "V7", "I"], "and reads it so");
		this.assertFloatEquals(cheap.extra, 0.2, "what the choice costs in the notes");
		this.assert((cheap.cost + cheap.extra) < plain.cost, "the whole is cheaper than without choosing");
		this.assertEquals(dear.chosen, [0, 0, 0, 0, 0, 0], "not when the notes would lose more than the passage gains");
		this.assertFloatEquals(dear.cost, plain.cost, "the fit is then the plain one");
		this.assertEquals(RLFit.choosing(RLFit.events([0, 3, 4, 0].collect { |d| c.triads.chord(d) }, c), regions).chosen, [0, 0, 0, 0], "chords without alternatives stay");
	}

	test_the_triads_take_a_hexatonic_cycle {
		var edo = RLEDO(12), ctx = RLChordContext(RLChordSpace.triads(edo));
		var fit = RLFit(RLFit.events(RLWalk.cycle(ctx, ctx.space.major(0), [\P, \L]).chords), RLRegions(edo)), seg = fit.segments.first;
		this.assertEquals([fit.segments.size, seg[\kind]], [1, \triads], "no key holds it: one passage among the triads");
		this.assertEquals(seg[\word], [\P, \L, \P, \L, \P, \L], "its word");
		this.assertEquals(seg[\patterns].collect { |p| [p[\unit], p[\repeats]] }, [[[\P, \L], 3]], "P then L, three times");
		this.assertEquals(fit.title(seg), "triads", "its title");
	}

	test_words_among_the_triads {
		var edo = RLEDO(12), sp = RLChordSpace.triads(edo), fit, seg;
		// E major, E major, E minor, C major, then Ab major, Ab minor, E major: no key holds them
		fit = RLFit(RLFit.events([sp.major(4), sp.major(4), sp.minor(4), sp.major(0), sp.major(8), sp.minor(8), sp.major(4)]), RLRegions(edo, 4, \major));
		seg = fit.segments.first;
		this.assertEquals([fit.segments.size, seg[\kind]], [1, \triads], "one passage among the triads");
		this.assertEquals(seg[\word], [\same, \P, \L, \PL, \P, \L], "each step by its shortest word in the order played, a triad that stays as same");
	}

	test_artificial_dominants_and_foreign_chords {
		var edo = RLEDO(12), reg = RLRegions(edo), fit, seg;
		var one = (pcs: [0, 4, 7], root: 0), four = (pcs: [5, 9, 0], root: 5), five = (pcs: [7, 11, 2], root: 7);
		// C major: I IV V I, V7 of V, V, I, a D flat major triad, I IV V I
		fit = RLFit([one, four, five, one, (pcs: [2, 6, 9, 0], root: 2), five, one, (pcs: [1, 5, 8], root: 1), one, four, five, one], reg);
		seg = fit.segments.first;
		this.assertEquals(fit.segments.size, 1, "one passage");
		this.assertEquals(seg[\numerals], ["I", "IV", "V", "I", "V7/V", "V", "I", "*C#", "I", "IV", "V", "I"],
			"an artificial dominant is named by where it leads, a foreign root by its note");
		this.assertEquals(fit.surprises.collect { |s| [s[\kind], s[\at]] }, [[\foreign, 7]], "the chord that leads nowhere is the surprise");
	}

	test_minor_with_its_substitutes {
		var edo = RLEDO(12), fit;
		// A minor: i iv V i, the dominant with the substitute seventh degree
		fit = RLFit([(pcs: [9, 0, 4], root: 9), (pcs: [2, 5, 9], root: 2), (pcs: [4, 8, 11], root: 4), (pcs: [9, 0, 4], root: 9)], RLRegions(edo, 9, \minor));
		this.assertEquals(fit.segments.collect { |s| [fit.title(s), s[\numerals]] }, [["A minor (t)", ["i", "iv", "V", "i"]]], "read in A minor, its V inside the key");
	}

	test_agreement_with_written_keys {
		var edo = RLEDO(12), c = RLScale.major(edo), chords = this.prIn(c, [0, 3, 4, 0]);
		chords.do { |ch| ch[\key] = [0, \major] };
		chords[3][\key] = [1, \major];
		this.assertEquals(RLFit(chords, RLRegions(edo)).agreement, [3, 4], "three quarter notes of four in the key an analyst wrote");
	}

	test_the_kinds_of_chords_in_a_key {
		// every step at one price, so that the regions tie and the fit stays in the one it was given: what is
		// read is the chords' kinds
		var edo = RLEDO(12), ch = { |root, pcs| (root: root, pcs: pcs, dur: 1) };
		var flat = { |n, more|
			var one = { IdentityDictionary[\first -> (1.0 ! n), \step -> ({ 1.0 ! n } ! n)] }, m = RLFit.handModel;
			m[\major] = one.value;
			m[\minor] = one.value;
			// and the triads dear, so that the chords are read in a key
			m[\same] = 5;
			m[\generator] = 5;
			m[\first_triad] = 5;
			more.keysValuesDo { |k, v| m[k] = v };
			m
		};
		var minorChords = [ch.(0, [0, 3, 7]), ch.(7, [7, 10, 2]), ch.(0, [0, 3, 7]), ch.(7, [7, 11, 2]), ch.(0, [0, 3, 7]), ch.(5, [5, 9, 0]), ch.(5, [5, 8, 0])];
		var blues = [ch.(0, [0, 4, 7]), ch.(0, [0, 4, 7, 10]), ch.(5, [5, 9, 0]), ch.(5, [5, 9, 0, 3]), ch.(0, [0, 4, 7])];
		this.assertEquals(RLFit(minorChords, RLRegions(edo, 0, \minor), flat.(9, ())).kinds, [0, 4, 0, 4, 0, 3, 3],
			"nine kinds: in C minor, G minor and G major are one kind, the fifth degree; F major and F minor the fourth");
		this.assertEquals(RLFit(minorChords, RLRegions(edo, 0, \minor), flat.(16, (forms: true))).kinds, [0, 4, 0, 11, 0, 10, 3],
			"sixteen: the chord with a raised tone is another kind, seven further on (V is not v, IV is not iv)");
		this.assertEquals(RLFit(blues, RLRegions(edo, 0, \major), flat.(9, ())).kinds, [0, 7, 3, 8, 0],
			"every tone counting: C7 before F is an artificial dominant, F7 is foreign to C major");
		this.assertEquals(RLFit(blues, RLRegions(edo, 0, \major), flat.(9, (added: true))).kinds, [0, 0, 3, 3, 0],
			"a seventh as a tone added: C7 is the tonic chord, F7 the fourth degree");
	}

	test_where_the_music_rests {
		// C long, F short, C long, read round F with every step at one price: nothing says whether C is the
		// tonic or F's dominant, and the fit stays where it was put. A model that has counted where music rests
		// (a tonic opens, lasts and closes) reads C major
		var edo = RLEDO(12), ch = { |root, pcs, dur| (root: root, pcs: pcs, dur: dur) };
		var chords = [ch.(0, [0, 4, 7], 4), ch.(5, [5, 9, 0], 1), ch.(0, [0, 4, 7], 4)];
		var flat = { |rests|
			var one = {
				var t = IdentityDictionary[\first -> (1.0 ! 9), \step -> ({ 1.0 ! 9 } ! 9)];
				if(rests) {
					t[\opens] = [0.5] ++ (4.0 ! 8);
					t[\closes] = [1.0] ++ (6.0 ! 8);
					t[\lasts] = [[3, 3, 2, 0.5]] ++ ({ [1.0, 1.0, 1.0, 3.0] } ! 8);
				};
				t
			}, m = RLFit.handModel;
			m[\major] = one.value;
			m[\minor] = one.value;
			m[\same] = 5;
			m[\generator] = 5;
			m[\first_triad] = 5;
			m
		};
		var plain = RLFit(chords, RLRegions(edo, 5, \major), flat.(false)), rested = RLFit(chords, RLRegions(edo, 5, \major), flat.(true));
		this.assertEquals(plain.segments.collect { |s| s[\name] }, [\T], "chords alone: read where it was put, F major, as V I V");
		this.assertEquals(rested.segments.collect { |s| s[\name] }, [\D], "where it opens, stays and closes: C major, as I IV I");
		this.assertEquals(rested.kinds, [0, 3, 0], "its kinds there");
		this.assertFloatEquals(rested.segments.sum { |s| s[\cost] }, rested.cost, "the passages' costs still add up to the fit's");
	}

	test_where_a_piece_is_at_home {
		// G major's chords read round C: the fit stays in the dominant region; read again round its home, the tonic
		var edo = RLEDO(12), g = RLScale.major(edo, 7), chords = this.prIn(g, [0, 3, 4, 0, 5, 1, 4, 0]);
		var fit = RLFit(chords, RLRegions(edo)), homed = RLFit.homed(chords, RLRegions(edo));
		this.assertEquals(fit.home, [1, \major], "read round C: at home in the dominant region");
		this.assertFloatEquals(fit.homeShare, 1, "all of its time");
		this.assertEquals(homed.regions.tonic, 7, "read again round G");
		this.assertEquals(homed.segments.collect { |s| s[\name] }, [\T], "its one passage is the tonic region");
		this.assertFloatEquals(homed.cost, fit.cost, "at the same cost");
		this.assertEquals(RLFit([], RLRegions(edo)).home, nil, "no chord, no home");
	}

	test_models {
		var m = RLFit.handModel, dearer = RLFit.handModel(IdentityDictionary[\region -> 10]);
		this.assertEquals([m[\major][\first].size, m[\major][\step].size, m[\change][\minor].size], [9, 9, 6], "nine kinds of chord, six classes of change");
		this.assertFloatEquals(m[\major][\step][4][0], 1.0, "V to I: an ascending progression onto the tonic");
		this.assertFloatEquals(m[\major][\step][0][4], 1.5, "I to V: a descending one");
		this.assertFloatEquals(dearer[\change][\major][1], 10, "an entry changed");
		this.assertException({ RLFit.readModel("/nonexistent/model.json") }, Error, "a missing model file is an error");
	}

	test_a_score_and_its_coverage {
		var edo = RLEDO(12), notes, score, fit;
		// C E G for two quarter notes with a passing D, then F A C
		notes = [[0, 2, 0], [0, 2, 4], [0, 1, 7], [1, 1, 2], [2, 2, 5], [2, 2, 9], [2, 2, 0]].collect { |n| (onset: n[0], dur: n[1], pitch: n[2], pc: n[2] % 12, mn: 1) };
		score = RLScore(edo, notes);
		this.assertEquals(score.duration, 4, "its length");
		this.assertEquals(score.weights(0, 2)[2], 1, "the D sounds one quarter note");
		this.assertEquals(score.coverage(0, 2, [0, 4, 7]), [5, 6], "the C major triad holds five quarter notes of six");
		this.assertEquals(score.sounding(1.5, 2.5).size, 6, "notes sounding across a span");
		fit = RLFit([(pcs: [0, 4, 7], root: 0, onset: 0, dur: 2), (pcs: [5, 9, 0], root: 5, onset: 2, dur: 2),
			(pcs: [7, 11, 2], root: 7, onset: 4, dur: 2), (pcs: [0, 4, 7], root: 0, onset: 6, dur: 2)], RLRegions(edo));
		this.assertEquals(fit.coverage(score).first[\chords], [11, 12], "the passage's chords hold eleven of twelve");
		this.assertEquals(fit.coverage(score).first[\natural], [12, 12], "its scale holds all");
		this.assert(fit.report(score).contains("C major (T)"), "a report names the passage");
	}

	test_regions_of_other_modes {
		// a model that names other modes gives them regions, each with its own table; here the hand-set costs,
		// major and minor made dearer so that the Mixolydian is taken where its scale holds the chords
		var edo = RLEDO(12), r = RLRegions(edo, 0, \major), tri, model, dear, chords, fit, open, modal, bad;
		tri = { |root, minor = false| (pcs: [root, (root + if(minor) { 3 } { 4 }) % 12, (root + 7) % 12], root: root, key: [1, \major]) };
		model = RLFit.handModel((modes: [\major, \minor, \mixolydian]));
		dear = { |t| IdentityDictionary[\first -> (t[\first] + 1), \step -> t[\step].collect { |row| row + 1 }] };
		model[\major] = dear.(model[\major]);
		model[\minor] = dear.(model[\minor]);
		// G F C G d F G: the Mixolydian on G
		chords = [tri.(7), tri.(5), tri.(0), tri.(7), tri.(2, true), tri.(5), tri.(7)].collect { |c, i| c[\onset] = i; c[\dur] = 1; c };
		fit = RLFit(chords, r, model);
		this.assertEquals(fit.modes, [\major, \minor, \mixolydian], "the modes the model names");
		this.assertEquals(fit.segments.collect { |s| s[\region] }, [[1, \mixolydian]], "one passage, in the Mixolydian on G");
		this.assertEquals(fit.title(fit.segments[0]), "G mixolydian", "its title");
		this.assertEquals(fit.segments[0][\numerals], ["I", "VII", "IV", "I", "v", "VII", "I"], "its chords are its own scale's");
		this.assertEquals(fit.agreement, [7, 7], "the key written G major is met by the Mixolydian on G: the same tonic, the same third");
		this.assertEquals(fit.data[\chords][0][\agrees], true, "chord by chord");
		this.assertEquals(RLFit(chords, r).states.any { |st| (st[\kind] == \region) and: { st[\region][1] == \mixolydian } }, false,
			"without the modes named, no such region");
		bad = RLFit.handModel;
		bad[\modes] = [\major, \minor, \dorian];
		this.assertException({ RLFit(chords, r, bad) }, Error, "a mode named with no table is refused");
		// the final: with a model that says so, another mode is offered on the root of the last chord alone,
		// and only to a piece that ends where it began
		this.assertEquals([fit.opening, fit.final], [7, 7], "the piece opens and ends on G");
		model[\final] = true;
		modal = { |f| f.states.select { |st| (st[\kind] == \region) and: { st[\region][1] == \mixolydian } }.collect { |st| r.tonicOf(st[\region]) }.asSet.asArray.sort };
		this.assertEquals(modal.(RLFit(chords, r, model)), [7], "the Mixolydian is offered on G alone");
		this.assertEquals(RLFit(chords, r, model).segments.collect { |s| s[\region] }, [[1, \mixolydian]], "and taken");
		open = chords.keep(6) ++ [tri.(0).putAll((onset: 6, dur: 1))];
		this.assertEquals(modal.(RLFit(open, r, model)).size, 0, "a piece that ends elsewhere than it began has no final to name a mode from");
		// substitutes of a style: the major scale with its seventh a tone below the tonic as a second form
		model[\substitutes] = IdentityDictionary[\major -> [-2]];
		fit = RLFit(chords, r, model);
		this.assertEquals(fit.states.detect { |st| st[\region] == [0, \major] }[\scale].alternates, [[6, 10]], "C major then holds B flat, on its seventh degree");
		this.assertEquals(fit.states.detect { |st| st[\region] == [0, \minor] }[\scale].alternates, RLScale.minor(edo, 0).alternates, "the minor keeps its own two");
	}

	test_a_stretch_in_no_key {
		// a model that asks for it ((nokey: true)) has a third context: chords that no key holds, each named
		// outright. Here whole-tone chords on two roots, foreign to every key and no triad; a foreign chord dear.
		var edo = RLEDO(12), r = RLRegions(edo), c = RLScale.major(edo), keyed = this.prIn(c, [0, 3, 4, 0, 5, 1, 4, 0]);
		var whole = Array.fill(30) { |i| (pcs: Array.series(6, i % 2, 2), root: i % 2, onset: 8 + i, dur: 1) };
		var model = RLFit.handModel((foreign: 12, nokey: true));
		var plain = RLFit(keyed ++ whole, r, RLFit.handModel((foreign: 12))), fit = RLFit(keyed ++ whole, r, model);
		this.assertEquals(plain.states.any { |st| st[\kind] == \free }, false, "not offered unless the model asks");
		this.assertEquals(fit.segments.collect { |s| [s[\first], s[\last], s[\kind]] }, [[0, 7, \region], [8, 37, \free]], "with it: C major, then no key");
		this.assertEquals(fit.title(fit.segments[1]), "no key", "its title");
		this.assertFloatEquals(fit.segments[1][\cost], (30 * 72.log2) + model[\context], "each chord one of 12 roots and 6 types, and the change into it");
		this.assert(fit.cost < plain.cost, "the shorter reading");
		this.assertEquals(fit.data[\chords][8][\kind], "named", "a chord there is named, not foreign");
		this.assertEquals(fit.data[\passages][1][\kind], "free", "as data");
		this.assertEquals(fit.segments[1][\numerals].keep(3), ["C", "C#", "C"], "its chords by their roots");
		this.assertEquals(RLFit(keyed, r, model).segments.collect { |s| s[\kind] }, [\region], "a piece in a key stays in it");
		this.assert(RLFit.choosing(keyed ++ whole, r, model).segments.size == 2, "the same with the passage choosing");
	}

	test_regions_on_every_circle_of_fifths {
		// 15 steps: the fifth (9 steps) reaches 5 of the 15 tones, so there are three circles of fifths, and the
		// keys round a tonic have the tonics of one. A model that asks for it ((circles: true)) has them all.
		var edo = RLEDO(15), r = RLRegions(edo), up = RLScale.major(edo, 1), piece, plain, fit, twelve;
		this.assertEquals([r.circles, RLRegions(RLEDO(12)).circles, RLRegions(RLEDO(19)).circles, RLRegions(RLEDO(20)).circles], [3, 1, 1, 4], "how many circles");
		this.assertEquals([r.regions(1).size, r.regions(1, nil, true).size], [6, 18], "the regions of one circle, of every circle");
		this.assertEquals(r.tonicOf([1, \major, 2]), 11, "a fifth up (9 steps) on the circle two steps higher");
		this.assertEquals([r.relation([0, \major], [0, \major, 1]), r.nameOf([0, \major, 1])], [5, nil], "another circle is distant, and has no name on the chart");
		piece = this.prIn(up, [0, 3, 4, 0, 5, 1, 4, 0]);
		plain = RLFit(piece, r);
		fit = RLFit(piece, r, RLFit.handModel((circles: true)));
		// a circle of five tones comes round within the span: each of the 15 tonics is one region a mode, not three
		this.assertEquals(fit.states.count { |st| st[\kind] == \region }, 30, "every tonic once, major and minor");
		this.assertEquals(fit.states.select { |st| st[\kind] == \region }.collect { |st| r.tonicOf(st[\region]) }.asSet.size, 15, "all fifteen tonics");
		this.assertEquals(r.regions(7, nil, true).select { |x| (x[2] ? 0) == 0 }.collect { |x| x[0] }.asSet.asArray.sort, [-2, -1, 0, 1, 2], "the fifths nearest the tonic");
		this.assertEquals(RLRegions(RLEDO(24)).regions(7, nil, true).size, 2 * 30, "a circle of twelve tones keeps its span");
		this.assertEquals(fit.segments.collect { |s| s[\region] }, [[0, \major, 1]], "a piece in the major key a step above the tonic: read there");
		this.assertEquals(fit.segments[0][\numerals], ["I", "IV", "V", "I", "vi", "ii", "V", "I"], "its chords the key's own");
		this.assertEquals(fit.title(fit.segments[0]), "1 major", "its title");
		this.assert(fit.cost < plain.cost, "cheaper than any reading on the central circle");
		this.assertEquals(fit.data[\states].detect { |st| st[\region] == [0, "major", 1] }[\tonic], 1, "as data: the region with its circle");
		// the entries price a chord alike (each asks for \division): a reading that may use more contexts is
		// never the dearer one; and a chord named among 15 roots is dearer than among twelve
		this.assert(RLFit(piece, r, RLFit.handModel((circles: true, nokey: true))).cost <= (fit.cost + 1e-9), "both contexts: no dearer than the circles alone");
		this.assert(RLFit(piece, r, RLFit.handModel((circles: true, nokey: true))).cost <= (RLFit(piece, r, RLFit.handModel((nokey: true))).cost + 1e-9), "nor than no key alone");
		this.assert(RLFit(piece, r, RLFit.handModel((division: true))).cost >= (plain.cost - 1e-9), "named among 15 roots: no cheaper than among twelve");
		twelve = this.prIn(RLScale.major(RLEDO(12)), [0, 3, 4, 0]);
		this.assertFloatEquals(RLFit(twelve ++ [(pcs: [1, 6, 10], root: 1, onset: 4, dur: 1)], RLRegions(RLEDO(12)), RLFit.handModel((division: true))).cost,
			RLFit(twelve ++ [(pcs: [1, 6, 10], root: 1, onset: 4, dur: 1)], RLRegions(RLEDO(12))).cost, "in twelve notes \\division changes nothing");
		this.assertEquals(RLFit(twelve, RLRegions(RLEDO(12)), RLFit.handModel((circles: true))).states.size, RLFit(twelve, RLRegions(RLEDO(12))).states.size,
			"twelve notes have one circle: nothing more");
	}

	test_spelled_notes_in_other_divisions {
		this.assertEquals(RLScore.pitchOf(RLEDO(12), 68, -4), 8, "A flat above middle C in 12 steps");
		this.assertEquals(RLScore.pitchOf(RLEDO(19), 68, -4), 13, "in 19 steps");
		this.assertEquals(RLScore.pitchOf(RLEDO(19), 68, 8), 12, "G sharp is a step lower there");
		this.assertEquals(RLScore.pitchOf(RLEDO(12), 53, -1), -7, "the F below middle C");
	}
}
