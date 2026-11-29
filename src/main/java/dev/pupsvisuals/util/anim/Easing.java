package dev.pupsvisuals.util.anim;

public enum Easing {
	LINEAR {
		@Override
		public double apply(double t) {
			return t;
		}
	},
	EASE_OUT_QUAD {
		@Override
		public double apply(double t) {
			double inv = 1.0 - t;
			return 1.0 - inv * inv;
		}
	},
	EASE_OUT_CUBIC {
		@Override
		public double apply(double t) {
			double inv = 1.0 - t;
			return 1.0 - inv * inv * inv;
		}
	},
	EASE_OUT_QUART {
		@Override
		public double apply(double t) {
			double inv = 1.0 - t;
			return 1.0 - inv * inv * inv * inv;
		}
	},
	EASE_IN_OUT_CUBIC {
		@Override
		public double apply(double t) {
			return t < 0.5 ? 4.0 * t * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 3) / 2.0;
		}
	},
	EASE_OUT_BACK {
		@Override
		public double apply(double t) {
			double c1 = 1.70158;
			double c3 = c1 + 1.0;
			double p = t - 1.0;
			return 1.0 + c3 * p * p * p + c1 * p * p;
		}
	};

	public abstract double apply(double t);
}
