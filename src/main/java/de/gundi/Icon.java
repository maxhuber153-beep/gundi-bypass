package de.gundi;

/** Symbole aus Linien {x1, y1, x2, y2} und Kreisen {x, y, radius}. */
enum Icon {
	BYPASS(new double[][] {{12, 12, 19, 5}}, new double[][] {{12, 12, 9}, {12, 12, 3.5}}),
	FINDER(new double[][] {{15, 15, 21, 21}}, new double[][] {{10, 10, 6.5}}),
	VISUALS(new double[][] {{2, 12, 7, 7}, {7, 7, 12, 5.5}, {12, 5.5, 17, 7}, {17, 7, 22, 12},
			{2, 12, 7, 17}, {7, 17, 12, 18.5}, {12, 18.5, 17, 17}, {17, 17, 22, 12}}, new double[][] {{12, 12, 3}}),
	MISC(new double[][] {{4, 4, 10, 4}, {10, 4, 10, 10}, {10, 10, 4, 10}, {4, 10, 4, 4},
			{14, 4, 20, 4}, {20, 4, 20, 10}, {20, 10, 14, 10}, {14, 10, 14, 4},
			{4, 14, 10, 14}, {10, 14, 10, 20}, {10, 20, 4, 20}, {4, 20, 4, 14},
			{14, 14, 20, 14}, {20, 14, 20, 20}, {20, 20, 14, 20}, {14, 20, 14, 14}}, new double[0][]),
	MACROS(new double[][] {{3, 6, 21, 6}, {21, 6, 21, 18}, {21, 18, 3, 18}, {3, 18, 3, 6},
			{7, 10, 7.5, 10}, {12, 10, 12.5, 10}, {16.5, 10, 17, 10}, {8, 14, 16, 14}}, new double[0][]),
	OPTION(new double[][] {{3, 7, 12, 7}, {18, 7, 21, 7}, {3, 17, 6, 17}, {12, 17, 21, 17}},
			new double[][] {{15, 7, 3}, {9, 17, 3}});

	private final double[][] lines;
	private final double[][] circles;

	Icon(double[][] lines, double[][] circles) {
		this.lines = lines;
		this.circles = circles;
	}

	/** Abstand eines Punktes zum nächsten Strich. */
	double distance(double x, double y) {
		double best = 99;
		for (double[] l : lines) {
			double dx = l[2] - l[0];
			double dy = l[3] - l[1];
			double t = Math.max(0, Math.min(1, ((x - l[0]) * dx + (y - l[1]) * dy) / (dx * dx + dy * dy)));
			best = Math.min(best, Math.hypot(x - l[0] - t * dx, y - l[1] - t * dy));
		}
		for (double[] c : circles) {
			best = Math.min(best, Math.abs(Math.hypot(x - c[0], y - c[1]) - c[2]));
		}
		return best;
	}
}
