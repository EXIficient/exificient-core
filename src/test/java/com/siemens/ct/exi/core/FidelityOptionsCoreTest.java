/*
 * Copyright (c) 2026 Siemens AG
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.  IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 *
 */


package com.siemens.ct.exi.core;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.exceptions.UnsupportedOption;

/**
 * EXI 1.0 (5.4): strict does not allow Preserve.comments, pis, dtd, prefixes
 * or selfContained. The options are refused in either order, so that a stream
 * is not written with other options than the ones asked for.
 */
public class FidelityOptionsCoreTest extends TestCase {

	private static final String[] NOT_WITH_STRICT = {
			FidelityOptions.FEATURE_COMMENT, FidelityOptions.FEATURE_PI,
			FidelityOptions.FEATURE_DTD, FidelityOptions.FEATURE_PREFIX,
			FidelityOptions.FEATURE_SC };

	public void testStrictThenOther() throws Exception {
		for (String key : NOT_WITH_STRICT) {
			FidelityOptions fo = FidelityOptions.createDefault();
			fo.setFidelity(FidelityOptions.FEATURE_STRICT, true);
			try {
				fo.setFidelity(key, true);
				fail("strict with " + key);
			} catch (UnsupportedOption e) {
				// expected
			}
			assertTrue(fo.isStrict());
			assertFalse(fo.isFidelityEnabled(key));
		}
	}

	public void testOtherThenStrict() throws Exception {
		for (String key : NOT_WITH_STRICT) {
			FidelityOptions fo = FidelityOptions.createDefault();
			fo.setFidelity(key, true);
			try {
				fo.setFidelity(FidelityOptions.FEATURE_STRICT, true);
				fail(key + " with strict");
			} catch (UnsupportedOption e) {
				// expected
			}
			assertFalse(fo.isStrict());
			assertTrue(fo.isFidelityEnabled(key));
		}
	}

	public void testStrictWithLexicalValues() throws Exception {
		FidelityOptions fo = FidelityOptions.createDefault();
		fo.setFidelity(FidelityOptions.FEATURE_LEXICAL_VALUE, true);
		fo.setFidelity(FidelityOptions.FEATURE_STRICT, true);
		assertTrue(fo.isStrict());
		assertTrue(fo.isFidelityEnabled(FidelityOptions.FEATURE_LEXICAL_VALUE));

		fo = FidelityOptions.createStrict();
		fo.setFidelity(FidelityOptions.FEATURE_LEXICAL_VALUE, true);
		assertTrue(fo.isStrict());
		assertTrue(fo.isFidelityEnabled(FidelityOptions.FEATURE_LEXICAL_VALUE));

		// turning an option off is always allowed
		fo.setFidelity(FidelityOptions.FEATURE_PREFIX, false);
		assertTrue(fo.isStrict());
	}
}
