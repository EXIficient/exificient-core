/*
 * Copyright (c) 2027 Siemens AG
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

package com.siemens.ct.exi.core.grammars.grammar;

import javax.xml.namespace.QName;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.context.QNameContext;
import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.grammars.event.StartElement;

/**
 * Productions learned after stopLearning() only keep the event codes right. The
 * time to look a production up must not depend on their number.
 */
public class StopLearningCoreTest extends TestCase {

	public void testLookup() {
		BuiltInElement grammar = new BuiltInElement();
		StartElement a = new StartElement(qName(0, "a"));
		grammar.learnStartElement(a);
		assertEquals(0, grammar.getStartElementProduction("", "a")
				.getEventCode());

		grammar.stopLearning();
		for (int i = 0; i < 10; i++) {
			grammar.learnStartElement(new UnusedStartElement(qName(0, "a")));
			grammar.learnStartElement(new UnusedStartElement(qName(1, "b")));
		}

		assertEquals(22, grammar.getNumberOfEvents());
		assertSame(a, grammar.getStartElementProduction("", "a").getEvent());
		assertEquals(20, grammar.getStartElementProduction("", "a")
				.getEventCode());
		assertSame(a, grammar.getProduction(EventType.START_ELEMENT)
				.getEvent());
		assertEquals(21, grammar.getProduction(EventType.END_ELEMENT)
				.getEventCode());
		assertNull(grammar.getStartElementProduction("", "b"));
		assertNull(grammar.getAttributeProduction("", "b"));
		assertNull(grammar.getProduction(EventType.CHARACTERS));
	}

	private static QNameContext qName(int localNameId, String localName) {
		return new QNameContext(0, localNameId, new QName(localName));
	}

	private static class UnusedStartElement extends StartElement {
		UnusedStartElement(QNameContext qName) {
			super(qName);
		}

		@Override
		public boolean isEventType(EventType type) {
			throw new AssertionError("Looked at " + this);
		}
	}
}
