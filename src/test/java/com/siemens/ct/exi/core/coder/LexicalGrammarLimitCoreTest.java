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

package com.siemens.ct.exi.core.coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;

import javax.xml.namespace.QName;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.CodingMode;
import com.siemens.ct.exi.core.Constants;
import com.siemens.ct.exi.core.EXIBodyDecoder;
import com.siemens.ct.exi.core.EXIBodyEncoder;
import com.siemens.ct.exi.core.EXIFactory;
import com.siemens.ct.exi.core.FidelityOptions;
import com.siemens.ct.exi.core.context.GrammarContext;
import com.siemens.ct.exi.core.context.GrammarUriContext;
import com.siemens.ct.exi.core.context.QNameContext;
import com.siemens.ct.exi.core.grammars.SchemaInformedGrammars;
import com.siemens.ct.exi.core.grammars.event.EndDocument;
import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.grammars.event.StartDocument;
import com.siemens.ct.exi.core.grammars.event.StartElementGeneric;
import com.siemens.ct.exi.core.grammars.grammar.DocEnd;
import com.siemens.ct.exi.core.grammars.grammar.Document;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedDocContent;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedGrammar;
import com.siemens.ct.exi.core.exceptions.EXIException;
import com.siemens.ct.exi.core.helpers.DefaultEXIFactory;
import com.siemens.ct.exi.core.values.StringValue;

/**
 * The EXI profile limits grammar learning with an inserted
 * xsi:type="xsd:anyType". Preserve.lexicalValues codes the type as a string,
 * which a decoder cannot resolve if the prefixes are not preserved.
 */
public class LexicalGrammarLimitCoreTest extends TestCase {

	/** The limit is kept with productions that are never used instead. */
	public void testBuiltInProductions() throws Exception {
		for (CodingMode mode : CodingMode.values()) {
			byte[] unlimited = encode(createFactory(mode));
			for (int limit = 0; limit < 9; limit++) {
				EXIFactory factory = createFactory(mode);
				factory.setMaximumNumberOfBuiltInProductions(limit);
				byte[] exi = encode(factory);
				assertEquals(mode + " " + limit,
						"<a x=1><b>t</b><b y=2>u</b><c></c></a>",
						decode(factory, exi));
				if (limit < 3) {
					// the second b does not use what the first b has learned
					assertFalse(mode + " " + limit,
							Arrays.equals(unlimited, exi));
				}
			}
		}
	}

	/** There is no other way to keep this limit. */
	public void testBuiltInElementGrammars() throws Exception {
		for (CodingMode mode : CodingMode.values()) {
			EXIFactory factory = createFactory(mode);
			factory.setMaximumNumberOfBuiltInElementGrammars(0);
			try {
				encode(factory);
				fail("xsi:type without a prefix for xsd:anyType");
			} catch (EXIException e) {
				assertTrue(e.getMessage(),
						e.getMessage().contains("requires prefixes"));
			}
		}
	}

	private static EXIFactory createFactory(CodingMode mode) throws Exception {
		EXIFactory factory = DefaultEXIFactory.newInstance();
		factory.setGrammars(createGrammars());
		factory.setFidelityOptions(FidelityOptions.createDefault());
		factory.getFidelityOptions().setFidelity(
				FidelityOptions.FEATURE_LEXICAL_VALUE, true);
		factory.setCodingMode(mode);
		return factory;
	}

	private static byte[] encode(EXIFactory factory) throws Exception {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EXIBodyEncoder encoder = factory.createEXIBodyEncoder();
		encoder.setOutputStream(baos);
		encoder.encodeStartDocument();
		encoder.encodeStartElement("", "a", null);
		encoder.encodeAttribute("", "x", null, new StringValue("1"));
		encoder.encodeStartElement("", "b", null);
		encoder.encodeCharacters(new StringValue("t"));
		encoder.encodeEndElement();
		encoder.encodeStartElement("", "b", null);
		encoder.encodeAttribute("", "y", null, new StringValue("2"));
		encoder.encodeCharacters(new StringValue("u"));
		encoder.encodeEndElement();
		encoder.encodeStartElement("", "c", null);
		encoder.encodeEndElement();
		encoder.encodeEndElement();
		encoder.encodeEndDocument();
		encoder.flush();
		return baos.toByteArray();
	}

	private static String decode(EXIFactory factory, byte[] exi)
			throws Exception {
		EXIBodyDecoder decoder = factory.createEXIBodyDecoder();
		decoder.setInputStream(new ByteArrayInputStream(exi));
		StringBuilder document = new StringBuilder();
		boolean startTag = false;
		for (EventType next = decoder.next(); next != null; next = decoder
				.next()) {
			boolean attribute = next == EventType.ATTRIBUTE
					|| next == EventType.ATTRIBUTE_GENERIC_UNDECLARED;
			if (startTag && !attribute) {
				document.append('>');
				startTag = false;
			}
			switch (next) {
			case START_DOCUMENT:
				decoder.decodeStartDocument();
				break;
			case START_ELEMENT:
			case START_ELEMENT_GENERIC:
			case START_ELEMENT_GENERIC_UNDECLARED:
				document.append('<').append(
						decoder.decodeStartElement().getLocalName());
				startTag = true;
				break;
			case ATTRIBUTE:
			case ATTRIBUTE_GENERIC_UNDECLARED:
				document.append(' ')
						.append(decoder.decodeAttribute().getLocalName())
						.append('=').append(decoder.getAttributeValue());
				break;
			case CHARACTERS:
			case CHARACTERS_GENERIC_UNDECLARED:
				document.append(decoder.decodeCharacters());
				break;
			case END_ELEMENT:
			case END_ELEMENT_UNDECLARED:
				document.append("</")
						.append(decoder.decodeEndElement().getLocalName())
						.append('>');
				break;
			case END_DOCUMENT:
				decoder.decodeEndDocument();
				break;
			default:
				fail("Unexpected event " + next);
			}
		}
		return document.toString();
	}

	/** Builds the grammars of a schema that declares no elements. */
	private static SchemaInformedGrammars createGrammars() {
		QNameContext[] xsdNames = qNames(3, Constants.XML_SCHEMA_NS_URI,
				Constants.LOCAL_NAMES_XSD);
		GrammarUriContext[] uris = {
				new GrammarUriContext(0, "", new QNameContext[0]),
				new GrammarUriContext(1, Constants.XML_NS_URI, qNames(1,
						Constants.XML_NS_URI, Constants.LOCAL_NAMES_XML)),
				new GrammarUriContext(2,
						Constants.XML_SCHEMA_INSTANCE_NS_URI, qNames(2,
								Constants.XML_SCHEMA_INSTANCE_NS_URI,
								Constants.LOCAL_NAMES_XSI)),
				new GrammarUriContext(3, Constants.XML_SCHEMA_NS_URI, xsdNames) };

		DocEnd docEnd = new DocEnd("DocEnd");
		docEnd.addTerminalProduction(new EndDocument());
		SchemaInformedGrammar docContent = new SchemaInformedDocContent(
				"DocContent");
		docContent.addProduction(new StartElementGeneric(), docEnd);
		Document document = new Document("Document");
		document.addProduction(new StartDocument(), docContent);

		int qNames = Constants.LOCAL_NAMES_XML.length
				+ Constants.LOCAL_NAMES_XSI.length + xsdNames.length;
		return new SchemaInformedGrammars(new GrammarContext(uris, qNames),
				document, null, null);
	}

	private static QNameContext[] qNames(int uriId, String uri,
			String[] localNames) {
		QNameContext[] qNames = new QNameContext[localNames.length];
		for (int n = 0; n < localNames.length; n++) {
			qNames[n] = new QNameContext(uriId, n, new QName(uri,
					localNames[n]));
		}
		return qNames;
	}
}
