package com.Executor;

import com.Executor.RunQuery;
import com.Executor.pre_process;

import java.util.Scanner;

public class MainExecutor {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\nEnter command to execute:");
            System.out.println("  run_query <start_range> <end_range> <buffer_size>");
            System.out.println("  run_query_index <start_range> <end_range> <buffer_size>");
            System.out.println("  pre_process <buffer_size> <output_prefix> [default output_prefix -> data_files]");
            System.out.println("Type 'exit' to quit.");

            String input = scanner.nextLine();
            System.out.println("You entered: " + input);

            if (input.trim().equalsIgnoreCase("exit")) {
                System.out.println("Exiting...");
                break;
            }

            String[] inputArgs = input.trim().split("\\s+");

            if (inputArgs.length == 0) {
                System.err.println("Error: No command provided.");
                continue;
            }

            String command = inputArgs[0];

            switch (command) {
                case "run_query":
                    if (inputArgs.length != 4) {
                        System.err.println("Error: Invalid number of arguments for run_query.");
                        System.err.println("Usage: run_query <start_range> <end_range> <buffer_size>");
                    } else {
                        String[] runArgs = { inputArgs[1], inputArgs[2], inputArgs[3] };
                        RunQuery.main(runArgs);
                    }
                    break;
                
                case "run_query_index":
                    if (inputArgs.length != 4) {
                        System.err.println("Error: Invalid number of arguments for run_query_index.");
                        System.err.println("Usage: run_query_index <start_range> <end_range> <buffer_size>");
                    } else {
                        String[] runIndexArgs = { inputArgs[1], inputArgs[2], inputArgs[3] };
                        RunQueryIndex.main(runIndexArgs);
                    }
                    break;

                case "pre_process":
                    if (inputArgs.length != 3) {
                        System.err.println("Error: Invalid number of arguments for pre_process.");
                        System.err.println("Usage: pre_process <buffer_size> <output_prefix>");
                    } else {
                        String[] preArgs = { inputArgs[1], inputArgs[2] };
                        pre_process.main(preArgs);
                    }
                    break;

                default:
                    System.err.println("Error: Unknown command \"" + command + "\".");
                    System.err.println("Valid commands are: run_query, pre_process");
            }
        }

        scanner.close();
    }
}
