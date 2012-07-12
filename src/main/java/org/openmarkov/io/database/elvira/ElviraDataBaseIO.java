/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/


package org.openmarkov.io.database.elvira;

import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map.Entry;

import org.openmarkov.core.io.database.CaseDatabase;
import org.openmarkov.core.io.database.CaseDatabaseReader;
import org.openmarkov.core.io.database.CaseDatabaseWriter;
import org.openmarkov.core.io.database.exception.UnableToCreateFile;
import org.openmarkov.core.io.database.exception.UnableToOpenDBException;
import org.openmarkov.core.io.database.exception.UnknownNetworkTypeException;
import org.openmarkov.core.io.database.plugin.CaseDatabaseFormat;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.VariableType;

import antlr.RecognitionException;
import antlr.TokenStreamException;

/** This class contains some routines to load a database from a '.dbc' file 
 * (the format used by Elvira). 
 * @author joliva
 * @author manuel       
 * @author fjdiez               
 * @version 1.0
 * @since OpenMarkov 1.0 */
@CaseDatabaseFormat(extension = "dbc", name = "ElviraDB")
public class ElviraDataBaseIO implements CaseDatabaseReader, CaseDatabaseWriter{
    
    private HashMap<String, Object> ioNet;
    
    /**
     * Opens a database file (in '.dbc' format) and creates the associated 
     * network 
     *
     * @param fileName <code>String</code> with the name of the 
     * file where the network is saved.
     * @return <code>int[][]</code> matrix with the cases in the database.
     * @throws Exception if the file does not exist or the file format is not 
     * correct.
     */
    public CaseDatabase load(String fileName) throws IOException {
    	ElviraDBParser parser;
    	FileInputStream fileStream = null;
    	HashMap <String,String> properties = new HashMap<String, String>();

    	try {
    	    fileStream = new FileInputStream(fileName);
    		parser = new ElviraDBParser(new ElviraDBLexer(fileStream));
    		ioNet = parser.database();                   
    		ProbNet probNet = (ProbNet) ioNet.get("ProbNet");
    		for (Entry<String, Object> property : ioNet.entrySet())
            	properties.put(property.getKey(), property.getValue().
            			toString());
            probNet.additionalProperties = properties;
    		return new CaseDatabase(probNet, parser.getCases());
    	} catch (RecognitionException e) {
			e.printStackTrace();
    		throw new IOException("RecognitionException open DBFile: " + 
    				fileName);
		} catch (TokenStreamException e) {
			e.printStackTrace();
    		throw new IOException("TokenStreamException in file: " + 
    				fileName);
		} finally {
    		if (fileStream != null) {
    			fileStream.close();
    		}
    	}
    }
    
    /** @param fileName We suppose that this <code>String</code> contains also
     *   the path
     * @param probNet <code>ProbNet</code>
     * @param cases <code>int[][]</code>
     * @throws UnableToCreateFile 
     * @throws UnableToOpenDBException */
    public void save(String fileName, CaseDatabase database)
            throws IOException{
            // InfoNet infoNet = createInfoElviraNet(probNet);
    		HashMap<String, String> infoNet = database.getProbNet ().additionalProperties;
            if (infoNet == null) {
                    throw new IOException("The probNet lacks of IONet.");
            }
            save(fileName, infoNet, database.getCases (), database.getProbNet ());
    }

    /** @param fileName <code>String</code>
     * @param infoNet <code>HashMap</code> 
     * @param cases <code>int[][]</code>
     * @throws UnableToOpenDBException 
     * @throws UnableToCreateFile */
    public void save (String fileName,
                      HashMap<String, String> infoNet,
                      int[][] cases,
                      ProbNet probNet)
        throws IOException
    {
        FileWriter writer;
        PrintWriter out;
        writer = new FileWriter (fileName);
        out = new PrintWriter (writer);
        try
        {
            save (out, probNet, cases);
            out.close ();
        }
        catch (UnknownNetworkTypeException e)
        {
            e.printStackTrace ();
        }
    }

    /**
     * This method writes the <code>BayesNet</code> in a file
     * @param out <code>PrintWriter</code>
     * @param probNet <code>ProbNet</code>
     */
    private void save (PrintWriter out, ProbNet probNet, int[][] cases)
        throws UnknownNetworkTypeException
    {
        writePreamble (out, probNet.additionalProperties, cases.length);
        writeNodes (out, probNet);
        writeRelation (out, cases);
    }

    /** @param out <code>PrintWriter</code>
     * @param infoNet <code>HashMap</code> 
     * @throws UnknownNetworkTypeException */
    private void writePreamble (PrintWriter out,
                                HashMap<String, String> infoNet,
                                int numCases) throws UnknownNetworkTypeException
    {
            // preamble comment
            out.println("//	   Network");
            out.println("//	   Elvira format");
            out.println();

            // bnet or influence diagram
//            @SuppressWarnings("unused")
//            Object object = infoNet.get("BayesNet");
//            if (object != null) {
                    out.print("data-base ");
//            } else {
//                    throw new UnknownNetworkTypeException ();
//            }
            out.print('"'); 
            String name = infoNet.get("Name");
            if (name != null) {
                out.println(name + '"' + " {");
            } else {
                    out.println("NoNameNet" + '"' + " {");
            }
            out.println();

            out.println("number-of-cases = " + numCases + ";");

            // adittionalProperties bnet comment
            out.println("//		 Network Properties");
            out.println();

            // kindofgraph = "...";
            String objKindOfGraph = infoNet.get("KindOfGraph");
            if (objKindOfGraph != null) {
                    out.println("kindofgraph = " + '"' + objKindOfGraph + '"' + 
                            ';');
            }

            // title = "...";
            String title = infoNet.get("TitleNet");
            if (title != null) {
                    out.print("title = ");
                    out.print('"');
                    out.print(title); 
                    out.print('"');
                    out.println(";");
            }

            // comment = "...";
            String comment = infoNet.get("CommentNet");
            if (comment != null) {
                    out.print("comment = ");
                    out.print('"');
                    out.print(comment);
                    out.print('"');
                    out.println(";");
            }

            // author = "...";
            String author = infoNet.get("AuthorNet");
            if (author != null) {
                    out.print("author = ");
                    out.print('"');
                    out.print(author);
                    out.print('"');
                    out.println(";");
            }

            // whochanged = "...";
            String whochanged = infoNet.get("WhoChanged");
            if (whochanged != null) {
                    out.print("whochanged = ");
                    out.print('"');
                    out.print(whochanged);
                    out.print('"');
                    out.println(";");
            }

            // whenchanged = "...";
            String whenchanged = infoNet.get("WhenChanged");
            if (whenchanged != null) {
                    out.print("whenchanged = ");
                    out.print('"');
                    out.print(whenchanged);
                    out.print('"');
                    out.println(";");
            }

            // visualprecision = "...";
            String objVisualPrecision = infoNet.get("VisualPrecision");
            if (objVisualPrecision != null) {
                    out.println(
                            "visualprecision = " + '"' + objVisualPrecision 
                            + '"' + ';');
            }

            // version = ...;
            String objVersion = infoNet.get("Version");
            if (objVersion != null) {
                    out.println("version = " + objVersion + ';');
            }

            // node default states
            Object objDefaultStates = infoNet.get("DefaultNodeStates");
            if (objDefaultStates != null) {
                    String[] defaultStates = (String[])objDefaultStates;
                    out.print("default node states = (");
                    for (int i = 0; i < defaultStates.length - 1; i++) {
                            out.print('"' + defaultStates[i] + '"' + " , ");
                    }
                    out.println(
                            '"' + defaultStates[defaultStates.length - 1] + '"' 
                            + ");");
            }
            out.println();
    }

    /** @param out <code>PrintWriter</code>
	 * @param infoNet <code>InfoNet</code> */
    private static void writeNodes (PrintWriter out, ProbNet probNet)
    {
		// write coment
		out.println("// Variables");
		out.println();

		// write nodes
		ArrayList<ProbNode> probNodes = probNet.getProbNodes();
		for (ProbNode probNode : probNodes) {
            if(probNode.getVariable().getName().contains(" ")){
                out.print("node \"" + probNode.getVariable().getName() + "\"(");
            }
            else {
            	out.print("node " + probNode.getVariable().getName() + "(");
            }

			VariableType variableKind = 
				probNode.getVariable().getVariableType();
			switch (variableKind) {
			case FINITE_STATES: {
				out.print("finite-states");
				break;
			}
			case NUMERIC: {
				out.print("continuous");
				break;
			}
			case DISCRETIZED: {
				out.print("hybrid");
				break;
			}
			}

			out.println(") {");

			// write title
			String title = probNode.additionalProperties.get("Title");
			if (title != null) {
				out.print("title = ");
				out.print('"');
				out.print(title);
				out.print('"');
				out.println(';');
			}

			// write comment
			String comment = probNode.additionalProperties.get("Comment");
			if (comment != null) {
				out.print("comment = ");
				out.print('"');
				out.print(comment);
				out.print('"');
				out.println(';');
			}

			// write kind of node
			NodeType nodeType = probNode.getNodeType();
			String nodeKindName = nodeType.name().toString();
			nodeKindName.toLowerCase();
			out.println("kind-of-node = " + nodeKindName.toLowerCase() + ";");

			// write kind of variable
			variableKind =
				probNode.getVariable().getVariableType();
			out.print("type-of-variable = ");
			switch (variableKind) {
			case FINITE_STATES: {
				out.print("finite-states");
				break;
			}
			case NUMERIC: {
				out.print("continuous");
				break;
			}
			case DISCRETIZED: {
				out.print("hybrid");
				break;
			}
			}
			out.println(';');

			// write posX
			Integer coordinateX = (probNode.additionalProperties.
					get("CoordinateX")!= null)? Integer.parseInt(probNode.additionalProperties.get("CoordinateX")): Math.round((float)probNode.getNode().getCoordinateX());
			out.println("pos_x =" + coordinateX.toString() + ";");

			// write posY
			Integer coordinateY = (probNode.additionalProperties.
					get("CoordinateY")!= null)? Integer.parseInt(probNode.additionalProperties.
						get("CoordinateY")): Math.round((float)probNode.getNode().getCoordinateY());;
			out.println("pos_y =" + coordinateY.toString() + ";");

			// write node relevance
			Double relevance = probNode.getRelevance();
			if ((relevance != null) && (relevance.doubleValue() >
					Double.MIN_VALUE)) {
				out.println("relevance = " + relevance.toString() + ";");
			}

			// write purpose node
			String purpose = (String)probNode.additionalProperties.
				get("Purpose");
			if (purpose != null) {
				out.print("purpose = ");
				out.print('"');
				out.print(purpose);
				out.print('"');
				out.println(';');
			}

			// write number of states
			if (variableKind != VariableType.NUMERIC) { 
				boolean defaultStates = false;
				if ((probNode.additionalProperties.get("UseDefaultStates") 
						!= null)
					  && probNode.additionalProperties.get("UseDefaultStates").
					  	equals("true")) {
					defaultStates = true;
					out.print("//");
				}
				out.println("num-states = " + probNode.getVariable().
						getNumStates() + ";");
				if (!defaultStates) { // print states
					State[] states = probNode.getVariable().getStates();
					out.print("states = (");
					for (int i = 0; i < states.length - 1; i++) {
						if (isInteger(states[i].getName())) {
							out.print(states[i] + " ");
						} else {
							out.print('"' + states[i].getName() + '"' + " ");
						}
					}
					if (isInteger(states[states.length - 1].getName())) {
						out.println(states[states.length - 1] + ");");
					} else {
						out.println('"' + states[states.length - 1].getName() + 
								'"' + ");");
					}
				}
			} else {
				String min = probNode.additionalProperties.get("Min").
					toString();
				if (min != null) {
					out.println("min = " + min + ";");
				}
				String max = probNode.additionalProperties.get("Max").
					toString();
				if (max != null) {
					out.println("max = " + max + ";");
				}
				String precision =
					probNode.additionalProperties.get("Precision").toString();
				if (precision != null) {
					out.println("precision = " + precision + ";");
				}
			}

			// end of node
			out.println('}');
			out.println();
		}

	}

    /** @param out <code>PrintWriter</code> 
     * @param cases <code>int[][]</code> database cases */
    private static void writeRelation(PrintWriter out, int[][] cases) {

            out.println();

            out.println("relation  {");
            out.println("memory = true;");
            out.println("cases = (");

            for (int i = 0; i < cases.length; i++) {
                if (cases[i]!=null){
                    out.print("[");
                    for(int j = 0; j < cases[i].length-1; j++)
                        out.print(cases[i][j] + ",");
                    out.println(cases[i][cases[i].length-1] + "]");    
                }
            }
            out.println(");");
            out.println('}');
            out.println('}');
            out.println();
    }

    /** @param string with an integer or something else.
	 * @return <code>true</code> if <code>string</code> contains an integer. */
	private static boolean isInteger(String string) {
		try {
			int integer = Integer.parseInt(string);
			int numDigits = 0;
			do {
				integer = integer / 10;
				numDigits++;
			} while (integer > 0);
			if (numDigits != string.length()) {
				return false;
			}
		} catch (NumberFormatException n) {
			return false;
		}
		return true;
	}

}
