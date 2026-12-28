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

package com.siemens.ct.exi.core.coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import javax.xml.namespace.QName;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.Constants;
import com.siemens.ct.exi.core.EXIBodyDecoder;
import com.siemens.ct.exi.core.EXIBodyEncoder;
import com.siemens.ct.exi.core.EXIFactory;
import com.siemens.ct.exi.core.EncodingOptions;
import com.siemens.ct.exi.core.FidelityOptions;
import com.siemens.ct.exi.core.context.GrammarContext;
import com.siemens.ct.exi.core.context.GrammarUriContext;
import com.siemens.ct.exi.core.context.QNameContext;
import com.siemens.ct.exi.core.datatype.StringDatatype;
import com.siemens.ct.exi.core.grammars.SchemaInformedGrammars;
import com.siemens.ct.exi.core.grammars.event.Characters;
import com.siemens.ct.exi.core.grammars.event.EndDocument;
import com.siemens.ct.exi.core.grammars.event.EndElement;
import com.siemens.ct.exi.core.grammars.event.EventType;
import com.siemens.ct.exi.core.grammars.event.StartDocument;
import com.siemens.ct.exi.core.grammars.event.StartElement;
import com.siemens.ct.exi.core.grammars.event.StartElementGeneric;
import com.siemens.ct.exi.core.grammars.grammar.DocEnd;
import com.siemens.ct.exi.core.grammars.grammar.Document;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedDocContent;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedElement;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedFirstStartTag;
import com.siemens.ct.exi.core.grammars.grammar.SchemaInformedGrammar;
import com.siemens.ct.exi.core.helpers.DefaultEXIFactory;
import com.siemens.ct.exi.core.values.StringValue;

/**
 * xsi:nil="false" is left out by default. Canonical EXI (4.4) prohibits
 * pruning it, INCLUDE_INSIGNIFICANT_XSI_NIL keeps it, and so does
 * Preserve.lexicalValues.
 */
public class InsignificantXsiNilCoreTest extends TestCase {

	public void testDefault() throws Exception {
		assertXsiNilFalse(createFactory(), false);
	}

	public void testCanonical() throws Exception {
		EXIFactory factory = createFactory();
		factory.getEncodingOptions().setOption(EncodingOptions.CANONICAL_EXI);
		assertXsiNilFalse(factory, true);
	}

	public void testIncludeInsignificantXsiNil() throws Exception {
		EXIFactory factory = createFactory();
		factory.getEncodingOptions().setOption(
				EncodingOptions.INCLUDE_INSIGNIFICANT_XSI_NIL);
		assertXsiNilFalse(factory, true);
	}

	public void testLexicalValues() throws Exception {
		EXIFactory factory = createFactory();
		factory.getFidelityOptions().setFidelity(
				FidelityOptions.FEATURE_LEXICAL_VALUE, true);
		assertXsiNilFalse(factory, true);
	}

	private static EXIFactory createFactory() {
		EXIFactory factory = DefaultEXIFactory.newInstance();
		factory.setGrammars(createGrammars());
		factory.setFidelityOptions(FidelityOptions.createStrict());
		return factory;
	}

	/** Round trip of {@code <r xsi:nil="false">a</r>} */
	private static void assertXsiNilFalse(EXIFactory factory, boolean written)
			throws Exception {
		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		EXIBodyEncoder encoder = factory.createEXIBodyEncoder();
		encoder.setOutputStream(baos);
		encoder.encodeStartDocument();
		encoder.encodeStartElement("", "r", null);
		encoder.encodeAttributeXsiNil(new StringValue("false"), null);
		encoder.encodeCharacters(new StringValue("a"));
		encoder.encodeEndElement();
		encoder.encodeEndDocument();
		encoder.flush();

		EXIBodyDecoder decoder = factory.createEXIBodyDecoder();
		decoder.setInputStream(new ByteArrayInputStream(baos.toByteArray()));
		assertEquals(EventType.START_DOCUMENT, decoder.next());
		decoder.decodeStartDocument();
		assertEquals(EventType.START_ELEMENT, decoder.next());
		assertEquals(new QName("r"), decoder.decodeStartElement().getQName());
		EventType next = decoder.next();
		if (written) {
			assertEquals(EventType.ATTRIBUTE_XSI_NIL, next);
			decoder.decodeAttributeXsiNil();
			assertEquals("false", decoder.getAttributeValue().toString());
			next = decoder.next();
		}
		assertEquals(EventType.CHARACTERS, next);
		assertEquals("a", decoder.decodeCharacters().toString());
		assertEquals(EventType.END_ELEMENT, decoder.next());
		decoder.decodeEndElement();
		assertEquals(EventType.END_DOCUMENT, decoder.next());
		decoder.decodeEndDocument();
	}

	/**
	 * Builds the strict grammars of
	 * {@code <xs:element name="r" type="xs:string" nillable="true"/>}.
	 */
	private static SchemaInformedGrammars createGrammars() {
		QNameContext r = new QNameContext(0, 0, new QName("r"));
		QNameContext[] xsdNames = qNames(3, Constants.XML_SCHEMA_NS_URI,
				Constants.LOCAL_NAMES_XSD);
		GrammarUriContext[] uris = {
				new GrammarUriContext(0, "", new QNameContext[] { r }),
				new GrammarUriContext(1, Constants.XML_NS_URI, qNames(1,
						Constants.XML_NS_URI, Constants.LOCAL_NAMES_XML)),
				new GrammarUriContext(2,
						Constants.XML_SCHEMA_INSTANCE_NS_URI, qNames(2,
								Constants.XML_SCHEMA_INSTANCE_NS_URI,
								Constants.LOCAL_NAMES_XSI)),
				new GrammarUriContext(3, Constants.XML_SCHEMA_NS_URI, xsdNames) };

		SchemaInformedElement end = new SchemaInformedElement();
		end.addTerminalProduction(new EndElement());
		SchemaInformedFirstStartTag typeEmpty = new SchemaInformedFirstStartTag(
				end);
		typeEmpty.addTerminalProduction(new EndElement());
		SchemaInformedFirstStartTag start = new SchemaInformedFirstStartTag(end);
		start.addProduction(new Characters(new StringDatatype(null)), end);
		start.setNillable(true);
		start.setTypeEmpty(typeEmpty);
		StartElement seR = new StartElement(r);
		seR.setGrammar(start);
		r.setGlobalStartElement(seR);

		DocEnd docEnd = new DocEnd("DocEnd");
		docEnd.addTerminalProduction(new EndDocument());
		SchemaInformedGrammar docContent = new SchemaInformedDocContent(
				"DocContent");
		docContent.addProduction(new StartElementGeneric(), docEnd);
		docContent.addProduction(seR, docEnd);
		Document document = new Document("Document");
		document.addProduction(new StartDocument(), docContent);

		int qNames = 1 + Constants.LOCAL_NAMES_XML.length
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
