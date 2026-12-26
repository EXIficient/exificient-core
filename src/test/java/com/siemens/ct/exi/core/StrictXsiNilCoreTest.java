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

import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedFirstStartTag;

/**
 * EXI 1.0 (8.5.4.4.2): strict grammars have AT(xsi:nil) only for nillable
 * elements, and AT(xsi:type) only for types that can be cast.
 */
public class StrictXsiNilCoreTest extends TestCase {

	public void testNotNillable() {
		assertEventCodes(false, false);
		assertEventCodes(true, false);
	}

	public void testNillable() {
		assertEventCodes(false, true);
		assertEventCodes(true, true);
	}

	private static void assertEventCodes(boolean typeCastable, boolean nillable) {
		FidelityOptions strict = FidelityOptions.createStrict();
		SchemaInformedFirstStartTag grammar = new SchemaInformedFirstStartTag();
		grammar.setTypeCastable(typeCastable);
		grammar.setNillable(nillable);

		int xsiType = typeCastable ? 0 : Constants.NOT_FOUND;
		int xsiNil = nillable ? (typeCastable ? 1 : 0) : Constants.NOT_FOUND;
		assertEquals(xsiType, strict.get2ndLevelEventCode(
				EventType.ATTRIBUTE_XSI_TYPE, grammar));
		assertEquals(xsiNil, strict.get2ndLevelEventCode(
				EventType.ATTRIBUTE_XSI_NIL, grammar));

		// no event code beyond the number of productions
		int productions = strict.get2ndLevelCharacteristics(grammar);
		assertEquals((typeCastable ? 1 : 0) + (nillable ? 1 : 0), productions);
		assertNull(strict.get2ndLevelEventType(productions, grammar));
		if (nillable) {
			assertEquals(EventType.ATTRIBUTE_XSI_NIL,
					strict.get2ndLevelEventType(xsiNil, grammar));
		}
	}
}
