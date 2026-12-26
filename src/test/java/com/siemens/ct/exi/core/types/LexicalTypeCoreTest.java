/*
 * Copyright (c) 2007-2018 Siemens AG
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

package com.siemens.ct.exi.core.types;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Arrays;

import javax.xml.namespace.QName;

import junit.framework.TestCase;

import com.siemens.ct.exi.core.Constants;
import com.siemens.ct.exi.core.EXIFactory;
import com.siemens.ct.exi.core.FidelityOptions;
import com.siemens.ct.exi.core.context.QNameContext;
import com.siemens.ct.exi.core.datatype.Datatype;
import com.siemens.ct.exi.core.datatype.IntegerDatatype;
import com.siemens.ct.exi.core.datatype.strings.StringDecoderImpl;
import com.siemens.ct.exi.core.datatype.strings.StringEncoderImpl;
import com.siemens.ct.exi.core.exceptions.EXIException;
import com.siemens.ct.exi.core.grammars.SchemaInformedGrammars;
import com.siemens.ct.exi.core.helpers.DefaultEXIFactory;
import com.siemens.ct.exi.core.io.channel.BitDecoderChannel;
import com.siemens.ct.exi.core.io.channel.BitEncoderChannel;
import com.siemens.ct.exi.core.values.StringValue;

public class LexicalTypeCoreTest extends TestCase {

	/*
	 * EXI 1.0, 5.4: datatypeRepresentationMap does not take effect when the
	 * value of the Preserve.lexicalValues fidelity option is true
	 */
	public void testDatatypeRepresentationMapHasNoEffect() throws IOException,
			EXIException {
		byte[] withoutMap = encodeAndDecode(newFactory());

		EXIFactory otherType = newFactory();
		otherType.setDatatypeRepresentationMap(new QName[] { new QName(
				Constants.XML_SCHEMA_NS_URI, "decimal") },
				new QName[] { new QName(Constants.W3C_EXI_NS_URI, "string") });
		assertTrue(Arrays.equals(withoutMap,
				encodeAndDecode(otherType)));

		EXIFactory sameType = newFactory();
		sameType.setDatatypeRepresentationMap(new QName[] { new QName(
				Constants.XML_SCHEMA_NS_URI, "integer") },
				new QName[] { new QName(Constants.W3C_EXI_NS_URI, "string") });
		assertTrue(Arrays.equals(withoutMap,
				encodeAndDecode(sameType)));
	}

	private static EXIFactory newFactory() throws EXIException {
		EXIFactory factory = DefaultEXIFactory.newInstance();
		factory.setGrammars(new SchemaInformedGrammars(null, null, null, null));
		factory.getFidelityOptions().setFidelity(
				FidelityOptions.FEATURE_LEXICAL_VALUE, true);
		return factory;
	}

	private static byte[] encodeAndDecode(EXIFactory factory)
			throws IOException, EXIException {
		QNameContext context = new QNameContext(3, 0, new QName(
				Constants.XML_SCHEMA_NS_URI, "integer"));
		Datatype datatype = new IntegerDatatype(context);

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		BitEncoderChannel encoderChannel = new BitEncoderChannel(out);
		TypeEncoder encoder = factory.createTypeEncoder();
		assertTrue(encoder.isValid(datatype, new StringValue("+0012")));
		encoder.writeValue(context, encoderChannel, new StringEncoderImpl(true));
		encoderChannel.flush();

		TypeDecoder decoder = factory.createTypeDecoder();
		assertEquals(
				"+0012",
				decoder.readValue(
						datatype,
						context,
						new BitDecoderChannel(new ByteArrayInputStream(out
								.toByteArray())), new StringDecoderImpl(true))
						.toString());
		return out.toByteArray();
	}

}
